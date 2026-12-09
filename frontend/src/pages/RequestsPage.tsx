import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, ApiError } from '../lib/api';
import { formatDate, formatInr, formatPrNo } from '../lib/format';
import { useAuth } from '../context/AuthContext';
import { StatusBadge } from '../components/StatusBadge';
import { EmptyState, LoadingState } from '../components/UiStates';
import type { PurchaseRequest, RequestStatus } from '../types';

const ALL_STATUSES: RequestStatus[] = [
  'DRAFT',
  'PENDING_MANAGER',
  'PENDING_PROCUREMENT',
  'APPROVED',
  'REJECTED',
  'ORDERED',
];

export function RequestsPage() {
  const { user } = useAuth();
  const [requests, setRequests] = useState<PurchaseRequest[]>([]);
  const [statusFilter, setStatusFilter] = useState<RequestStatus | 'ALL'>('ALL');
  const [loading, setLoading] = useState(true);
  const [exporting, setExporting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const isProcurement = user?.role === 'PROCUREMENT';

  useEffect(() => {
    const url = isProcurement ? '/api/requests?all=true' : '/api/requests';
    api.get<PurchaseRequest[]>(url)
      .then(setRequests)
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to load requests'))
      .finally(() => setLoading(false));
  }, [isProcurement]);

  async function handleExportCsv() {
    setExporting(true);
    setError(null);
    try {
      const res = await fetch('/api/requests/export?status=ORDERED', { credentials: 'include' });
      if (!res.ok) throw new Error('Export failed');

      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'tally-export-ordered.csv';
      a.click();
      URL.revokeObjectURL(url);
    } catch {
      setError('Could not download Tally CSV export');
    } finally {
      setExporting(false);
    }
  }

  const counts = ALL_STATUSES.reduce<Record<RequestStatus, number>>(
    (acc, s) => ({ ...acc, [s]: requests.filter((r) => r.status === s).length }),
    {} as Record<RequestStatus, number>
  );

  const filtered = statusFilter === 'ALL'
    ? requests
    : requests.filter((r) => r.status === statusFilter);

  if (loading) return <LoadingState label="Loading purchase requests..." />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold text-slate-900">
            {isProcurement ? 'All Purchase Requests' : 'Purchase Requests'}
          </h1>
          <p className="text-sm text-slate-500">{requests.length} total request(s)</p>
        </div>

        <div className="flex items-center gap-3">
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value as RequestStatus | 'ALL')}
            className="rounded-md border bg-white px-3 py-2 text-sm text-slate-700 focus:border-emerald-600 focus:outline-none"
          >
            <option value="ALL">All Statuses</option>
            {ALL_STATUSES.map((s) => (
              <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>
            ))}
          </select>

          {isProcurement && (
            <button
              onClick={handleExportCsv}
              disabled={exporting}
              className="rounded-md bg-emerald-700 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-800 disabled:opacity-50"
            >
              {exporting ? 'Exporting...' : 'Export Tally CSV'}
            </button>
          )}
        </div>
      </div>

      {error && <div className="rounded-md bg-red-50 px-4 py-2 text-sm text-red-700">{error}</div>}

      <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
        {ALL_STATUSES.map((s) => {
          const active = statusFilter === s;
          return (
            <button
              key={s}
              onClick={() => setStatusFilter(active ? 'ALL' : s)}
              className={`rounded-lg border p-3 text-left transition ${
                active ? 'border-emerald-600 bg-emerald-50' : 'bg-white hover:bg-slate-50'
              }`}
            >
              <div className="text-2xl font-bold text-slate-900">{counts[s]}</div>
              <div className="mt-1">
                <StatusBadge status={s} />
              </div>
            </button>
          );
        })}
      </div>

      <div className="overflow-x-auto rounded-lg border bg-white shadow-sm">
        <table className="w-full text-left text-sm">
          <thead className="border-b bg-slate-50 text-xs uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Request #</th>
              <th className="px-4 py-3">Requester</th>
              <th className="px-4 py-3">Justification</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3">PO Number</th>
              <th className="px-4 py-3 text-right">Total (INR)</th>
              <th className="px-4 py-3">Created</th>
            </tr>
          </thead>
          <tbody className="divide-y">
            {filtered.length === 0 ? (
              <tr>
                <td colSpan={7} className="p-4">
                  <EmptyState
                    title="No purchase requests yet"
                    description="Create a request or adjust your status filter."
                    actionLabel="New Request"
                    actionTo="/requests/new"
                  />
                </td>
              </tr>
            ) : (
              filtered.map((pr) => (
                <tr key={pr.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-medium">
                    <Link to={`/requests/${pr.id}`} className="text-emerald-700 hover:underline">
                      {formatPrNo(pr.id)}
                    </Link>
                  </td>
                  <td className="px-4 py-3 text-slate-700">{pr.requesterName}</td>
                  <td className="max-w-xs truncate px-4 py-3 text-slate-600" title={pr.justification}>
                    {pr.justification}
                  </td>
                  <td className="px-4 py-3">
                    <StatusBadge status={pr.status} />
                  </td>
                  <td className="px-4 py-3 font-mono text-xs text-slate-600">
                    {pr.poNumber || '—'}
                  </td>
                  <td className="px-4 py-3 text-right font-semibold text-slate-900">
                    {formatInr(pr.totalAmount)}
                  </td>
                  <td className="px-4 py-3 text-slate-500">
                    {formatDate(pr.createdAt)}
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
