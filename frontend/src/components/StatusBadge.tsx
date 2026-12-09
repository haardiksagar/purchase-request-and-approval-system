import type { RequestStatus } from '../types';

const STATUS_STYLES: Record<RequestStatus, { label: string; classes: string }> = {
  DRAFT:               { label: 'Draft',               classes: 'bg-slate-100 text-slate-700' },
  PENDING_MANAGER:     { label: 'Pending Manager',     classes: 'bg-amber-100 text-amber-800' },
  PENDING_PROCUREMENT: { label: 'Pending Procurement', classes: 'bg-blue-100 text-blue-800' },
  APPROVED:            { label: 'Approved',            classes: 'bg-emerald-100 text-emerald-800' },
  REJECTED:            { label: 'Rejected',            classes: 'bg-red-100 text-red-700' },
  ORDERED:             { label: 'Ordered',             classes: 'bg-purple-100 text-purple-800' },
};

export function StatusBadge({ status }: { status: RequestStatus }) {
  const { label, classes } = STATUS_STYLES[status];
  return (
    <span className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${classes}`}>
      {label}
    </span>
  );
}
