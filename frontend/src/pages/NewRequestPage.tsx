import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api, ApiError } from '../lib/api';
import { formatInr } from '../lib/format';
import { friendlyErrorMessage } from '../lib/errorMessages';
import { useToast } from '../context/ToastContext';
import { AiDraftBox } from '../components/AiDraftBox';
import type { ParsedRequestResponse, Product, PurchaseRequest } from '../types';

interface LineRow {
  productId: number | '';
  quantity: number;
}

export function NewRequestPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [products, setProducts] = useState<Product[]>([]);
  const [rows, setRows] = useState<LineRow[]>([{ productId: '', quantity: 1 }]);
  const [neededByDate, setNeededByDate] = useState('');
  const [justification, setJustification] = useState('');

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    api.get<Product[]>('/api/products')
      .then(setProducts)
      .catch(() => setError('Could not load product catalogue'));
  }, []);

  const productById = new Map(products.map((p) => [p.id, p]));

  function handleAiParsed(parsed: ParsedRequestResponse) {
    if (parsed.items.length > 0) {
      setRows(parsed.items.map((i) => ({ productId: i.productId, quantity: i.quantity })));
    }
    if (parsed.neededByDate) setNeededByDate(parsed.neededByDate);
    if (parsed.justification) setJustification(parsed.justification);
    setError(null);
    setFieldErrors({});
  }

  function updateRow(index: number, patch: Partial<LineRow>) {
    setRows((prev) => prev.map((row, i) => (i === index ? { ...row, ...patch } : row)));
  }

  function removeRow(index: number) {
    setRows((prev) => (prev.length === 1 ? prev : prev.filter((_, i) => i !== index)));
  }

  function addRow() {
    setRows((prev) => [...prev, { productId: '', quantity: 1 }]);
  }

  const runningTotal = rows.reduce((sum, row) => {
    const product = row.productId ? productById.get(row.productId) : undefined;
    return sum + (product ? product.unitPriceInr * (row.quantity || 0) : 0);
  }, 0);

  async function saveRequest(submit: boolean) {
    setError(null);
    setFieldErrors({});

    const validItems = rows
      .filter((r): r is { productId: number; quantity: number } => r.productId !== '')
      .map((r) => ({ productId: r.productId, quantity: r.quantity }));

    if (validItems.length === 0) {
      setError('Select at least one product before saving.');
      return;
    }

    setSubmitting(true);
    try {
      const created = await api.post<PurchaseRequest>('/api/requests', {
        justification,
        neededByDate: neededByDate || null,
        items: validItems,
        submit,
      });
      showToast(submit ? 'Request submitted for approval.' : 'Draft saved.', 'success');
      navigate(`/requests/${created.id}`);
    } catch (err) {
      if (err instanceof ApiError && err.status === 400) {
        setError(friendlyErrorMessage(err));
        setFieldErrors(err.errors ?? {});
      } else {
        showToast(friendlyErrorMessage(err, 'Could not create purchase request'), 'error');
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <div>
        <h1 className="text-xl font-bold text-slate-900">New Purchase Request</h1>
        <p className="text-sm text-slate-500">
          Describe what you need in plain English or pick items directly from the INR catalogue.
        </p>
      </div>

      <AiDraftBox onParsed={handleAiParsed} />

      {error && (
        <div className="rounded-md bg-red-50 px-4 py-2.5 text-sm text-red-700">{error}</div>
      )}

      <div className="space-y-5 rounded-xl border bg-white p-6 shadow-sm">
        <div>
          <div className="mb-2 flex items-center justify-between">
            <label className="text-sm font-semibold text-slate-800">Line Items</label>
            <button
              type="button"
              onClick={addRow}
              className="text-sm font-medium text-emerald-700 hover:underline"
            >
              + Add Item
            </button>
          </div>

          <div className="space-y-2.5">
            {rows.map((row, idx) => {
              const selected = row.productId ? productById.get(row.productId) : undefined;
              const lineTotal = selected ? selected.unitPriceInr * (row.quantity || 0) : 0;
              const rowError =
                fieldErrors[`items[${idx}].quantity`] ?? fieldErrors[`items[${idx}].productId`];

              return (
                <div key={idx} className="space-y-1">
                  <div className="grid grid-cols-12 items-center gap-2">
                    <select
                      value={row.productId}
                      onChange={(e) =>
                        updateRow(idx, { productId: e.target.value ? Number(e.target.value) : '' })
                      }
                      className={`col-span-6 rounded-md border px-3 py-2 text-sm focus:border-emerald-600 focus:outline-none ${
                        rowError ? 'border-red-400' : ''
                      }`}
                    >
                      <option value="">Select a biotech product...</option>
                      {products.map((p) => (
                        <option key={p.id} value={p.id}>
                          {p.sku} — {p.name} ({formatInr(p.unitPriceInr)})
                        </option>
                      ))}
                    </select>

                    <input
                      type="number"
                      min={1}
                      value={row.quantity}
                      onChange={(e) => updateRow(idx, { quantity: Math.max(1, Number(e.target.value)) })}
                      className={`col-span-2 rounded-md border px-3 py-2 text-sm focus:border-emerald-600 focus:outline-none ${
                        rowError ? 'border-red-400' : ''
                      }`}
                    />

                    <div className="col-span-3 text-right text-sm font-medium text-slate-700">
                      {formatInr(lineTotal)}
                    </div>

                    <button
                      type="button"
                      onClick={() => removeRow(idx)}
                      disabled={rows.length === 1}
                      className="col-span-1 text-right text-xs text-slate-400 hover:text-red-600 disabled:opacity-30"
                      title="Remove item"
                    >
                      ✕
                    </button>
                  </div>
                  {rowError && <p className="text-xs text-red-600">{rowError}</p>}
                </div>
              );
            })}
          </div>
          {fieldErrors.items && <p className="mt-1 text-xs text-red-600">{fieldErrors.items}</p>}
        </div>

        <div className="max-w-xs">
          <label className="block text-sm font-semibold text-slate-800">Needed By Date</label>
          <input
            type="date"
            value={neededByDate}
            onChange={(e) => setNeededByDate(e.target.value)}
            className="mt-1 w-full rounded-md border px-3 py-2 text-sm focus:border-emerald-600 focus:outline-none"
          />
        </div>

        <div>
          <div className="flex items-center justify-between">
            <label className="text-sm font-semibold text-slate-800">Justification</label>
            <span
              className={`text-xs ${
                justification.trim().length < 20 ? 'text-amber-600' : 'text-emerald-700'
              }`}
            >
              {justification.trim().length} / 20 min chars
            </span>
          </div>
          <textarea
            rows={3}
            value={justification}
            onChange={(e) => setJustification(e.target.value)}
            placeholder="Explain the experiment, batch, or lab need (at least 20 characters)..."
            className={`mt-1 w-full rounded-md border px-3 py-2 text-sm focus:border-emerald-600 focus:outline-none ${
              fieldErrors.justification ? 'border-red-400' : ''
            }`}
          />
          {fieldErrors.justification && (
            <p className="mt-1 text-xs text-red-600">{fieldErrors.justification}</p>
          )}
        </div>

        <div className="flex flex-wrap items-center justify-between gap-4 border-t pt-4">
          <div>
            <span className="text-xs uppercase tracking-wide text-slate-500">Estimated Total</span>
            <div className="text-2xl font-bold text-slate-900">{formatInr(runningTotal)}</div>
          </div>

          <div className="flex gap-3">
            <button
              type="button"
              disabled={submitting}
              onClick={() => saveRequest(false)}
              className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
            >
              Save Draft
            </button>
            <button
              type="button"
              disabled={submitting}
              onClick={() => saveRequest(true)}
              className="rounded-md bg-emerald-700 px-5 py-2 text-sm font-semibold text-white hover:bg-emerald-800 disabled:opacity-50"
            >
              {submitting ? 'Submitting...' : 'Submit Request'}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
