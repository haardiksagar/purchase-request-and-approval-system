import { useState } from 'react';
import { api, ApiError } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { PurchaseRequest } from '../types';

interface ActionPanelProps {
  request: PurchaseRequest;
  onUpdated: (updated: PurchaseRequest) => void;
}

export function ActionPanel({ request, onUpdated }: ActionPanelProps) {
  const { user } = useAuth();
  const [comment, setComment] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  if (!user) return null;

  const isOwner = request.requesterName === user.fullName;
  const canSubmit = request.status === 'DRAFT' && isOwner;
  const canDecide =
    !isOwner &&
    ((request.status === 'PENDING_MANAGER' && user.role === 'MANAGER') ||
      (request.status === 'PENDING_PROCUREMENT' && user.role === 'PROCUREMENT'));
  const canOrder = request.status === 'APPROVED' && user.role === 'PROCUREMENT';

  if (!canSubmit && !canDecide && !canOrder) return null;

  async function runAction(path: string, body?: unknown) {
    setBusy(true);
    setError(null);
    try {
      const updated = await api.post<PurchaseRequest>(path, body);
      setComment('');
      onUpdated(updated);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Action failed');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="rounded-xl border border-emerald-200 bg-emerald-50/50 p-5">
      <h2 className="text-sm font-semibold text-emerald-900">Available Actions</h2>

      {error && (
        <div className="mt-3 rounded-md bg-red-50 px-3 py-2 text-sm text-red-700">{error}</div>
      )}

      {canSubmit && (
        <div className="mt-3 flex items-center justify-between gap-4">
          <p className="text-sm text-slate-700">
            This request is still a draft. Submit it to route for manager approval.
          </p>
          <button
            disabled={busy}
            onClick={() => runAction(`/api/requests/${request.id}/submit`)}
            className="rounded-md bg-emerald-700 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-800 disabled:opacity-50"
          >
            {busy ? 'Submitting...' : 'Submit for Approval'}
          </button>
        </div>
      )}

      {canDecide && (
        <div className="mt-3 space-y-3">
          <textarea
            rows={2}
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            placeholder="Optional review comment (e.g. budget verified, out of scope)..."
            className="w-full rounded-md border bg-white px-3 py-2 text-sm focus:border-emerald-600 focus:outline-none"
          />
          <div className="flex gap-3">
            <button
              disabled={busy}
              onClick={() =>
                runAction(`/api/requests/${request.id}/decision`, {
                  action: 'APPROVE',
                  comment: comment.trim() || null,
                })
              }
              className="rounded-md bg-emerald-700 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-800 disabled:opacity-50"
            >
              Approve
            </button>
            <button
              disabled={busy}
              onClick={() =>
                runAction(`/api/requests/${request.id}/decision`, {
                  action: 'REJECT',
                  comment: comment.trim() || null,
                })
              }
              className="rounded-md bg-red-600 px-4 py-2 text-sm font-semibold text-white hover:bg-red-700 disabled:opacity-50"
            >
              Reject
            </button>
          </div>
        </div>
      )}

      {canOrder && (
        <div className="mt-3 flex items-center justify-between gap-4">
          <p className="text-sm text-slate-700">
            All approvals complete. Mark as ordered to generate a Purchase Order number.
          </p>
          <button
            disabled={busy}
            onClick={() => runAction(`/api/requests/${request.id}/order`)}
            className="rounded-md bg-purple-700 px-4 py-2 text-sm font-semibold text-white hover:bg-purple-800 disabled:opacity-50"
          >
            {busy ? 'Ordering...' : 'Place Order & Issue PO'}
          </button>
        </div>
      )}
    </div>
  );
}
