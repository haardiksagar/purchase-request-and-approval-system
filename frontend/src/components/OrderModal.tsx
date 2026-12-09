import { useState, type FormEvent } from 'react';
import { api } from '../lib/api';
import { formatPrNo } from '../lib/format';
import { friendlyErrorMessage } from '../lib/errorMessages';
import { useToast } from '../context/ToastContext';
import type { PurchaseRequest } from '../types';

interface OrderModalProps {
  request: PurchaseRequest;
  onClose: () => void;
  onSuccess: () => Promise<void>;
}

export function OrderModal({ request, onClose, onSuccess }: OrderModalProps) {
  const { showToast, handleApiError } = useToast();
  const defaultPo = `PO-${new Date().getFullYear()}-${String(request.id).padStart(5, '0')}`;
  const [poNumber, setPoNumber] = useState(defaultPo);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      await api.post(`/api/requests/${request.id}/order`, { poNumber: poNumber.trim() });
      showToast(`${formatPrNo(request.id)} marked as ordered (${poNumber.trim()}).`, 'success');
      await onSuccess();
      onClose();
    } catch (err) {
      if (handleApiError(err, onSuccess)) {
        onClose();
      } else {
        setError(friendlyErrorMessage(err, 'Could not mark request as ordered'));
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 px-4">
      <div className="w-full max-w-md rounded-xl bg-white p-6 shadow-xl">
        <h2 className="text-lg font-bold text-slate-900">
          Mark {formatPrNo(request.id)} as Ordered
        </h2>
        <p className="mt-1 text-sm text-slate-500">
          Enter the Purchase Order number issued to the vendor.
        </p>

        <form onSubmit={handleSubmit} className="mt-4 space-y-4">
          {error && (
            <div className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-700">{error}</div>
          )}

          <div>
            <label className="block text-sm font-medium text-slate-700">PO Number</label>
            <input
              type="text"
              required
              value={poNumber}
              onChange={(e) => setPoNumber(e.target.value)}
              placeholder="PO-2026-00001"
              className="mt-1 w-full rounded-md border px-3 py-2 font-mono text-sm focus:border-purple-600 focus:outline-none"
            />
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onClose}
              disabled={submitting}
              className="rounded-md border px-4 py-2 text-sm font-medium text-slate-600 hover:bg-slate-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting || !poNumber.trim()}
              className="rounded-md bg-purple-700 px-4 py-2 text-sm font-semibold text-white hover:bg-purple-800 disabled:opacity-50"
            >
              {submitting ? 'Ordering...' : 'Mark Ordered'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
