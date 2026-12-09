import { useState } from 'react';
import { api } from '../lib/api';
import { formatPrNo } from '../lib/format';
import { friendlyErrorMessage } from '../lib/errorMessages';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { DecisionModal } from './DecisionModal';
import { OrderModal } from './OrderModal';
import type { PurchaseRequest } from '../types';

interface ActionPanelProps {
  request: PurchaseRequest;
  onMutated: () => Promise<void>;
}

export function ActionPanel({ request, onMutated }: ActionPanelProps) {
  const { user } = useAuth();
  const { showToast, handleApiError } = useToast();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [modal, setModal] = useState<'APPROVE' | 'REJECT' | 'ORDER' | null>(null);

  if (!user) return null;

  const isOwner = request.requesterName === user.fullName;
  const canSubmit = request.status === 'DRAFT' && isOwner;
  const canDecide =
    !isOwner &&
    ((request.status === 'PENDING_MANAGER' && user.role === 'MANAGER') ||
      (request.status === 'PENDING_PROCUREMENT' && user.role === 'PROCUREMENT'));
  const canOrder = request.status === 'APPROVED' && user.role === 'PROCUREMENT';

  if (!canSubmit && !canDecide && !canOrder) return null;

  async function handleSubmitDraft() {
    setBusy(true);
    setError(null);
    try {
      await api.post(`/api/requests/${request.id}/submit`);
      showToast(`${formatPrNo(request.id)} submitted for approval.`, 'success');
      await onMutated();
    } catch (err) {
      if (!handleApiError(err, onMutated)) {
        setError(friendlyErrorMessage(err, 'Submit failed'));
      }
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

      <div className="mt-3 flex flex-wrap gap-3">
        {canSubmit && (
          <button
            disabled={busy}
            onClick={handleSubmitDraft}
            className="rounded-md bg-emerald-700 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-800 disabled:opacity-50"
          >
            {busy ? 'Submitting...' : 'Submit for Approval'}
          </button>
        )}

        {canDecide && (
          <>
            <button
              onClick={() => setModal('APPROVE')}
              className="rounded-md bg-emerald-700 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-800"
            >
              Approve
            </button>
            <button
              onClick={() => setModal('REJECT')}
              className="rounded-md bg-red-600 px-4 py-2 text-sm font-semibold text-white hover:bg-red-700"
            >
              Reject
            </button>
          </>
        )}

        {canOrder && (
          <button
            onClick={() => setModal('ORDER')}
            className="rounded-md bg-purple-700 px-4 py-2 text-sm font-semibold text-white hover:bg-purple-800"
          >
            Mark Ordered
          </button>
        )}
      </div>

      {(modal === 'APPROVE' || modal === 'REJECT') && (
        <DecisionModal
          request={request}
          action={modal}
          onClose={() => setModal(null)}
          onSuccess={onMutated}
        />
      )}

      {modal === 'ORDER' && (
        <OrderModal
          request={request}
          onClose={() => setModal(null)}
          onSuccess={onMutated}
        />
      )}
    </div>
  );
}
