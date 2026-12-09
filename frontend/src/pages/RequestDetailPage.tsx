import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api, ApiError } from '../lib/api';
import { StatusBadge } from '../components/StatusBadge';
import { ActionPanel } from '../components/ActionPanel';
import { ApprovalTimeline } from '../components/ApprovalTimeline';
import type { PurchaseRequest } from '../types';

const formatInr = (amount: number) =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(amount);

const formatPrNo = (id: number) => `PR-${String(id).padStart(5, '0')}`;

export function RequestDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [request, setRequest] = useState<PurchaseRequest | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadDetail = useCallback(async () => {
    if (!id) return;
    try {
      const data = await api.get<PurchaseRequest>(`/api/requests/${id}`);
      setRequest(data);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not load purchase request');
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    loadDetail();
  }, [loadDetail]);

  if (loading) return <p className="text-sm text-slate-500">Loading request details...</p>;
  if (error || !request) {
    return (
      <div className="space-y-3">
        <div className="rounded-md bg-red-50 px-4 py-3 text-sm text-red-700">
          {error ?? 'Purchase request not found'}
        </div>
        <Link to="/requests" className="text-sm font-medium text-emerald-700 hover:underline">
          ← Back to Requests
        </Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-5xl space-y-6">
      <div>
        <Link to="/requests" className="text-sm text-slate-500 hover:text-emerald-700">
          ← Back to Requests
        </Link>

        <div className="mt-2 flex flex-wrap items-center justify-between gap-4">
          <div className="flex flex-wrap items-center gap-3">
            <h1 className="text-2xl font-bold text-slate-900">{formatPrNo(request.id)}</h1>
            <StatusBadge status={request.status} />
            {request.poNumber && (
              <span className="rounded-md bg-purple-100 px-2.5 py-0.5 font-mono text-xs font-semibold text-purple-800">
                {request.poNumber}
              </span>
            )}
          </div>

          <div className="text-right">
            <div className="text-xs uppercase tracking-wide text-slate-500">Total Amount</div>
            <div className="text-2xl font-bold text-slate-900">
              {formatInr(request.totalAmount)}
            </div>
          </div>
        </div>
      </div>

      <ActionPanel request={request} onMutated={loadDetail} />

      <div className="grid gap-4 rounded-xl border bg-white p-5 shadow-sm sm:grid-cols-3">
        <div>
          <div className="text-xs font-medium uppercase text-slate-400">Requester</div>
          <div className="mt-1 text-sm font-semibold text-slate-900">{request.requesterName}</div>
        </div>
        <div>
          <div className="text-xs font-medium uppercase text-slate-400">Created</div>
          <div className="mt-1 text-sm text-slate-700">
            {new Date(request.createdAt).toLocaleString('en-IN', {
              dateStyle: 'medium',
              timeStyle: 'short',
            })}
          </div>
        </div>
        <div>
          <div className="text-xs font-medium uppercase text-slate-400">Line Items</div>
          <div className="mt-1 text-sm text-slate-700">{request.items.length} item(s)</div>
        </div>
        <div className="sm:col-span-3 border-t pt-3">
          <div className="text-xs font-medium uppercase text-slate-400">Justification</div>
          <p className="mt-1 text-sm text-slate-800">{request.justification}</p>
        </div>
      </div>

      <div className="overflow-hidden rounded-xl border bg-white shadow-sm">
        <div className="border-b px-5 py-3">
          <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">
            Requested Items (Snapshotted Pricing)
          </h2>
        </div>
        <table className="w-full text-left text-sm">
          <thead className="border-b bg-slate-50 text-xs uppercase text-slate-500">
            <tr>
              <th className="px-5 py-3">Product</th>
              <th className="px-5 py-3 text-right">Qty</th>
              <th className="px-5 py-3 text-right">Unit Price (INR)</th>
              <th className="px-5 py-3 text-right">Line Total (INR)</th>
            </tr>
          </thead>
          <tbody className="divide-y">
            {request.items.map((item) => (
              <tr key={item.productId}>
                <td className="px-5 py-3 font-medium text-slate-900">{item.productName}</td>
                <td className="px-5 py-3 text-right text-slate-700">{item.quantity}</td>
                <td className="px-5 py-3 text-right text-slate-700">
                  {formatInr(item.unitPrice)}
                </td>
                <td className="px-5 py-3 text-right font-semibold text-slate-900">
                  {formatInr(item.lineTotal)}
                </td>
              </tr>
            ))}
          </tbody>
          <tfoot className="border-t bg-slate-50">
            <tr>
              <td colSpan={3} className="px-5 py-3 text-right text-sm font-semibold text-slate-700">
                Server-Computed Total
              </td>
              <td className="px-5 py-3 text-right text-base font-bold text-slate-900">
                {formatInr(request.totalAmount)}
              </td>
            </tr>
          </tfoot>
        </table>
      </div>

      <ApprovalTimeline request={request} />
    </div>
  );
}
