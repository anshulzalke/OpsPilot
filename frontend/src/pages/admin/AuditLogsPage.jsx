import { useCallback, useEffect, useState } from 'react';
import { Search } from 'lucide-react';
import { adminService } from '../../services/adminService';
import Card from '../../components/ui/Card';
import Badge from '../../components/ui/Badge';
import DataTable from '../../components/ui/DataTable';
import Pagination from '../../components/ui/Pagination';
import ErrorState from '../../components/ui/ErrorState';

export default function AuditLogsPage() {
  const [data, setData] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [action, setAction] = useState('');
  const [page, setPage] = useState(0);

  const loadLogs = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await adminService.listAuditLogs({
        page,
        size: 15,
        search: search || undefined,
        action: action || undefined,
      });
      setData(res);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load audit logs');
    } finally {
      setLoading(false);
    }
  }, [page, search, action]);

  useEffect(() => {
    loadLogs();
  }, [loadLogs]);

  const columns = [
    {
      key: 'createdAt',
      header: 'Timestamp (UTC)',
      render: (row) => (
        <span className="text-xs font-mono text-slate-600">
          {row.createdAt ? new Date(row.createdAt).toLocaleString() : '—'}
        </span>
      ),
    },
    {
      key: 'action',
      header: 'Action',
      render: (row) => (
        <Badge tone={row.action === 'LOGIN_FAILURE' ? 'red' : 'blue'}>{row.action}</Badge>
      ),
    },
    {
      key: 'actorEmail',
      header: 'Actor',
      render: (row) => <span className="text-xs font-medium text-slate-800">{row.actorEmail || 'System'}</span>,
    },
    {
      key: 'entity',
      header: 'Target',
      render: (row) => (
        <span className="text-xs text-slate-600">
          {row.entityType}
          {row.entityId ? ` #${row.entityId}` : ''}
        </span>
      ),
    },
    {
      key: 'details',
      header: 'Details',
      render: (row) => <span className="text-xs text-slate-700">{row.details || '—'}</span>,
    },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900 tracking-tight">System Audit Logs</h1>
        <p className="text-sm text-slate-500 mt-1">
          Immutable security and operational activity log across the platform.
        </p>
      </div>

      <Card padding={false}>
        <div className="p-4 border-b border-slate-100 flex flex-wrap items-center gap-3">
          <div className="relative flex-1 min-w-[220px]">
            <Search className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              placeholder="Search actor email, entity ID, or details..."
              value={search}
              onChange={(e) => {
                setPage(0);
                setSearch(e.target.value);
              }}
              className="w-full rounded-lg border border-slate-300 pl-9 pr-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
            />
          </div>
          <select
            value={action}
            onChange={(e) => {
              setPage(0);
              setAction(e.target.value);
            }}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700"
          >
            <option value="">All Actions</option>
            <option value="LOGIN_SUCCESS">LOGIN_SUCCESS</option>
            <option value="LOGIN_FAILURE">LOGIN_FAILURE</option>
            <option value="LOGOUT">LOGOUT</option>
            <option value="USER_REGISTERED">USER_REGISTERED</option>
            <option value="USER_CREATED">USER_CREATED</option>
            <option value="USER_ROLE_CHANGED">USER_ROLE_CHANGED</option>
            <option value="USER_STATUS_CHANGED">USER_STATUS_CHANGED</option>
            <option value="PASSWORD_CHANGED">PASSWORD_CHANGED</option>
          </select>
        </div>

        {error ? (
          <div className="p-6">
            <ErrorState message={error} onRetry={loadLogs} />
          </div>
        ) : (
          <>
            <DataTable columns={columns} rows={data.content} loading={loading} emptyTitle="No audit events found" />
            <Pagination
              page={data.page}
              totalPages={data.totalPages}
              totalElements={data.totalElements}
              onPageChange={setPage}
            />
          </>
        )}
      </Card>
    </div>
  );
}
