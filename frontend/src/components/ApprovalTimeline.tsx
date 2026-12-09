import type { Approval, ApprovalDecision, PurchaseRequest } from '../types';

const DECISION_STYLES: Record<ApprovalDecision, string> = {
  PENDING:  'bg-amber-100 text-amber-800',
  APPROVED: 'bg-emerald-100 text-emerald-800',
  REJECTED: 'bg-red-100 text-red-700',
};

const DOT_STYLES: Record<ApprovalDecision, string> = {
  PENDING:  'bg-amber-400',
  APPROVED: 'bg-emerald-600',
  REJECTED: 'bg-red-600',
};

const formatTimestamp = (iso: string | null) =>
  iso
    ? new Date(iso).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })
    : 'Awaiting decision';

export function ApprovalTimeline({ request }: { request: PurchaseRequest }) {
  return (
    <div className="rounded-xl border bg-white p-5 shadow-sm">
      <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">
        Approval Timeline
      </h2>

      <ol className="mt-4 space-y-5 border-l-2 border-slate-200 pl-5">
        <li className="relative">
          <span className="absolute -left-[27px] top-1 h-3 w-3 rounded-full bg-slate-400 ring-4 ring-white" />
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-sm font-semibold text-slate-900">Request Created</span>
            <span className="text-xs text-slate-500">{formatTimestamp(request.createdAt)}</span>
          </div>
          <p className="mt-0.5 text-sm text-slate-600">By {request.requesterName}</p>
        </li>

        {request.approvals.length === 0 ? (
          <li className="relative text-sm text-slate-400">
            <span className="absolute -left-[27px] top-1 h-3 w-3 rounded-full bg-slate-200 ring-4 ring-white" />
            Not submitted for approval yet.
          </li>
        ) : (
          request.approvals.map((step: Approval) => (
            <li key={step.stage} className="relative">
              <span
                className={`absolute -left-[27px] top-1 h-3 w-3 rounded-full ring-4 ring-white ${DOT_STYLES[step.decision]}`}
              />
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <span className="text-sm font-semibold text-slate-900">
                    {step.stage === 'MANAGER' ? 'Manager Review' : 'Procurement Review'}
                  </span>
                  <span
                    className={`rounded-full px-2 py-0.5 text-xs font-semibold ${DECISION_STYLES[step.decision]}`}
                  >
                    {step.decision}
                  </span>
                </div>
                <span className="text-xs text-slate-500">{formatTimestamp(step.decidedAt)}</span>
              </div>

              <p className="mt-0.5 text-sm text-slate-600">
                {step.approverName ? `Decided by ${step.approverName}` : 'Pending reviewer action'}
              </p>

              {step.comment && (
                <p className="mt-1.5 rounded-md bg-slate-50 px-3 py-2 text-sm italic text-slate-700">
                  “{step.comment}”
                </p>
              )}
            </li>
          ))
        )}

        {request.status === 'ORDERED' && (
          <li className="relative">
            <span className="absolute -left-[27px] top-1 h-3 w-3 rounded-full bg-purple-600 ring-4 ring-white" />
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-sm font-semibold text-purple-900">Purchase Order Issued</span>
              {request.poNumber && (
                <span className="rounded bg-purple-50 px-2 py-0.5 font-mono text-xs font-semibold text-purple-800">
                  {request.poNumber}
                </span>
              )}
            </div>
          </li>
        )}
      </ol>
    </div>
  );
}
