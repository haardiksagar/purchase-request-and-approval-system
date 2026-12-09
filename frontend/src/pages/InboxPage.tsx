import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, ApiError } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { StatusBadge } from '../components/StatusBadge';
import { DecisionModal } from '../components/DecisionModal';
import { OrderModal } from '../components/OrderModal';
import type { PurchaseRequest } from '../types';

type ActiveModal =
  | { type: 'APPROVE' | 'REJECT'; request: PurchaseRequest }
  | { type: 'ORDER'; request: PurchaseRequest }
  | null;

const formatInr = (amount: number) =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(amount);

const formatPrNo = (id: number) => `PR-${String(id).padStart(5, '0')}`;

export function InboxPage() {
  const { user } = useAuth();
  const [items, setItems] = useState<PurchaseRequest[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [modal, setModal] = useState<ActiveModal>(null);

  const loadInbox = useCallback(async () => {
    if (!user) return;
    setError(null);
    try {
      const all = await api.get<PurchaseRequest[]>('/api/requests');
      const actionable = all.filter((pr) => {
        if (pr.requesterName === user.fullName) return false;
        if (user.role === 'MANAGER') return pr.status === 'PENDING_MANAGER';
        if (user.role === 'PROCUREMENT') {
          return pr.status === 'PENDING_PROCUREMENT' || pr.status === 'APPROVED';
        }
        return false;
      });
      setItems(actionable);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load inbox');
    } finally {
      setLoading(false);
    }
  }, [user]);

  useEffect(() => {
    loadInbox();
  }, [loadInbox]);

  if (user?.role === 'EMPLOYEE') {
    return (
      <div className="rounded-xl border bg-white p-6 text-sm text-slate-600">
        The approver inbox is only available to Managers and Procurement.
      </div>
    );
  }

  if (loading) return <p className="text-sm text-slate-500">Loading inbox...</p>;

  return (
    <div className="space-y-5">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-bold text-slate-900">Approver Inbox</h1>
          <p className="text-sm text-slate-500">
            {items.length} actionable request(s) awaiting your review
          </p>
        </div>
        <button
          onClick={loadInbox}
          className="rounded-md border bg-white px-3 py-1.5 text-sm text-slate-600 hover:bg-slate-50"
        >
          Refresh
        </button>
      </div>

      {error && <div className="rounded-md bg-red-50 px-4 py-2 text-sm text-red-700">{error}</div>}

      {items.length === 0 ? (
        <div className="rounded-xl border bg-white p-10 text-center text-sm text-slate-500">
          All caught up — no pending requests need your action right now.
        </div>
      ) : (
        <div className="space-y-3">
          {items.map((pr) => (
            <div
              key={pr.id}
              className="flex flex-wrap items-center justify-between gap-4 rounded-xl border bg-white p-5 shadow-sm"
            >
              <div className="min-w-0 flex-1 space-y-1">
                <div className="flex flex-wrap items-center gap-2.5">
                  <Link
                    to={`/requests/${pr.id}`}
                    className="text-base font-bold text-emerald-700 hover:underline"
                  >
                    {formatPrNo(pr.id)}
                  </Link>
                  <StatusBadge status={pr.status} />
                  <span className="text-sm font-semibold text-slate-900">
                    {formatInr(pr.totalAmount)}
                  </span>
                </div>
                <p className="text-sm text-slate-700">{pr.justification}</p>
                <p className="text-xs text-slate-400">
                  Requested by {pr.requesterName} • {pr.items.length} item(s) •{' '}
                  {new Date(pr.createdAt).toLocaleDateString('en-IN')}
                </p>
              </div>

              <div className="flex items-center gap-2">
                {pr.status === 'APPROVED' ? (
                  <button
                    onClick={() => setModal({ type: 'ORDER', request: pr })}
                    className="rounded-md bg-purple-700 px-4 py-2 text-sm font-semibold text-white hover:bg-purple-800"
                  >
                    Mark Ordered
                  </button>
                ) : (
                  <>
                    <button
                      onClick={() => setModal({ type: 'APPROVE', request: pr })}
                      className="rounded-md bg-emerald-700 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-800"
                    >
                      Approve
                    </button>
                    <button
                      onClick={() => setModal({ type: 'REJECT', request: pr })}
                      className="rounded-md bg-red-600 px-4 py-2 text-sm font-semibold text-white hover:bg-red-700"
                    >
                      Reject
                    </button>
                  </>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {modal && (modal.type === 'APPROVE' || modal.type === 'REJECT') && (
        <DecisionModal
          request={modal.request}
          action={modal.type}
          onClose={() => setModal(null)}
          onSuccess={loadInbox}
        />
      )}

      {modal && modal.type === 'ORDER' && (
        <OrderModal
          request={modal.request}
          onClose={() => setModal(null)}
          onSuccess={loadInbox}
        />
      )}
    </div>
  );
}
