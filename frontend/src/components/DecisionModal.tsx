import { useState, type FormEvent } from 'react';
import { api } from '../lib/api';
import { formatPrNo } from '../lib/format';
import { friendlyErrorMessage } from '../lib/errorMessages';
import { useToast } from '../context/ToastContext';
import type { PurchaseRequest } from '../types';

interface DecisionModalProps {
  request: PurchaseRequest;
  action: 'APPROVE' | 'REJECT';
  onClose: () => void;
  onSuccess: () => Promise<void>;
}

export function DecisionModal({ request, action, onClose, onSuccess }: DecisionModalProps) {
  const { showToast, handleApiError } = useToast();
  const [comment, setComment] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const isApprove = action === 'APPROVE';

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      await api.post(`/api/requests/${request.id}/decision`, {
        action,
        comment: comment.trim() || null,
      });
      showToast(
        isApprove ? `${formatPrNo(request.id)} approved.` : `${formatPrNo(request.id)} rejected.`,
        'success'
      );
      await onSuccess();
      onClose();
    } catch (err) {
      if (handleApiError(err, onSuccess)) {
        onClose();
      } else {
        setError(friendlyErrorMessage(err, 'Could not record decision'));
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 px-4">
      <div className="w-full max-w-md rounded-xl bg-white p-6 shadow-xl">
        <h2 className="text-lg font-bold text-slate-900">
          {isApprove ? 'Approve' : 'Reject'} {formatPrNo(request.id)}
        </h2>
        <p className="mt-1 text-sm text-slate-500">
          Requested by {request.requesterName}
        </p>

        <form onSubmit={handleSubmit} className="mt-4 space-y-4">
          {error && (
            <div className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-700">{error}</div>
          )}

          <div>
            <label className="block text-sm font-medium text-slate-700">
              Comment {!isApprove && <span className="text-red-500">*</span>}
            </label>
            <textarea
              rows={3}
              required={!isApprove}
              value={comment}
              onChange={(e) => setComment(e.target.value)}
              placeholder={
                isApprove
                  ? 'Optional approval note (e.g. Budget verified)...'
                  : 'Reason for rejection...'
              }
              className="mt-1 w-full rounded-md border px-3 py-2 text-sm focus:border-emerald-600 focus:outline-none"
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
              disabled={submitting}
              className={`rounded-md px-4 py-2 text-sm font-semibold text-white disabled:opacity-50 ${
                isApprove ? 'bg-emerald-700 hover:bg-emerald-800' : 'bg-red-600 hover:bg-red-700'
              }`}
            >
              {submitting ? 'Saving...' : isApprove ? 'Confirm Approval' : 'Confirm Rejection'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
