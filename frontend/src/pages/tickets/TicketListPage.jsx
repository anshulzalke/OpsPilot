import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Plus, Search } from 'lucide-react';
import { ticketService } from '../../services/ticketService';
import { categoryService } from '../../services/categoryService';
import { assignmentService } from '../../services/assignmentService';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { ROLES } from '../../constants/roles';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import DataTable from '../../components/ui/DataTable';
import Pagination from '../../components/ui/Pagination';
import ErrorState from '../../components/ui/ErrorState';
import { PriorityBadge, StatusBadge } from '../../components/tickets/TicketBadges';

export default function TicketListPage({
  title,
  subtitle,
  scope = 'default',
  detailBasePath,
  showCreateButton = false,
  allowClaim = false,
}) {
  const { user } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [data, setData] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [claimingId, setClaimingId] = useState(null);

  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('');
  const [priority, setPriority] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [page, setPage] = useState(0);

  useEffect(() => {
    categoryService.listActive().then(setCategories).catch(() => {});
  }, []);

  const fetchTickets = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await ticketService.listTickets({
        scope: scope === 'unassigned' ? 'unassigned' : undefined,
        status: status || undefined,
        priority: priority || undefined,
        categoryId: categoryId || undefined,
        search: search || undefined,
        page,
        size: 10,
      });
      setData(res);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load tickets');
    } finally {
      setLoading(false);
    }
  }, [scope, status, priority, categoryId, search, page]);

  useEffect(() => {
    fetchTickets();
  }, [fetchTickets]);

  const handleClaim = async (e, ticketId) => {
    e.stopPropagation();
    setClaimingId(ticketId);
    try {
      const claimed = await assignmentService.claimTicket(ticketId);
      showToast({
        type: 'success',
        title: `Claimed ${claimed.ticketNumber}`,
        message: 'Ticket moved to your assigned queue',
      });
      navigate(`/agent/tickets/${claimed.id}`);
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Claim failed',
        message: err.response?.data?.message || 'Could not claim ticket',
      });
    } finally {
      setClaimingId(null);
    }
  };

  const columns = [
    {
      key: 'ticketNumber',
      header: 'Ticket',
      render: (row) => (
        <div>
          <p className="font-mono text-xs font-semibold text-blue-600">{row.ticketNumber}</p>
          <p className="font-medium text-slate-900 line-clamp-1">{row.title}</p>
        </div>
      ),
    },
    {
      key: 'categoryName',
      header: 'Category',
      render: (row) => <span className="text-xs text-slate-700">{row.categoryName}</span>,
    },
    {
      key: 'priority',
      header: 'Priority',
      render: (row) => <PriorityBadge priority={row.priority} />,
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => <StatusBadge status={row.status} />,
    },
    {
      key: 'assignee',
      header: user?.role === ROLES.EMPLOYEE ? 'Assigned Agent' : 'Requester / Agent',
      render: (row) => (
        <div className="text-xs">
          {user?.role !== ROLES.EMPLOYEE && (
            <p className="font-medium text-slate-800">{row.requesterName}</p>
          )}
          <p className="text-slate-500">
            {row.assignedAgentName ? `Agent: ${row.assignedAgentName}` : 'Unassigned'}
          </p>
        </div>
      ),
    },
    {
      key: 'createdAt',
      header: 'Created',
      render: (row) => (
        <span className="text-xs text-slate-500">
          {row.createdAt ? new Date(row.createdAt).toLocaleDateString() : '—'}
        </span>
      ),
    },
  ];

  if (allowClaim) {
    columns.push({
      key: 'claim',
      header: 'Action',
      render: (row) => (
        <Button
          size="sm"
          loading={claimingId === row.id}
          onClick={(e) => handleClaim(e, row.id)}
        >
          Claim Ticket
        </Button>
      ),
    });
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">{title}</h1>
          <p className="text-sm text-slate-500 mt-1">{subtitle}</p>
        </div>
        {showCreateButton && (
          <Link to="/employee/tickets/new">
            <Button>
              <Plus className="h-4 w-4" />
              Raise New Ticket
            </Button>
          </Link>
        )}
      </div>

      <Card padding={false}>
        <div className="p-4 border-b border-slate-100 flex flex-wrap items-center gap-3">
          <div className="relative flex-1 min-w-[200px]">
            <Search className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              placeholder="Search ticket # or title..."
              value={search}
              onChange={(e) => {
                setPage(0);
                setSearch(e.target.value);
              }}
              className="w-full rounded-lg border border-slate-300 pl-9 pr-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
            />
          </div>

          <select
            aria-label="Filter by status"
            value={status}
            onChange={(e) => {
              setPage(0);
              setStatus(e.target.value);
            }}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700"
          >
            <option value="">All Statuses</option>
            <option value="OPEN">OPEN</option>
            <option value="ASSIGNED">ASSIGNED</option>
            <option value="IN_PROGRESS">IN PROGRESS</option>
            <option value="PENDING">PENDING</option>
            <option value="RESOLVED">RESOLVED</option>
            <option value="CLOSED">CLOSED</option>
            <option value="REOPENED">REOPENED</option>
            <option value="CANCELLED">CANCELLED</option>
          </select>

          <select
            aria-label="Filter by priority"
            value={priority}
            onChange={(e) => {
              setPage(0);
              setPriority(e.target.value);
            }}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700"
          >
            <option value="">All Priorities</option>
            <option value="CRITICAL">CRITICAL</option>
            <option value="HIGH">HIGH</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="LOW">LOW</option>
          </select>

          <select
            aria-label="Filter by category"
            value={categoryId}
            onChange={(e) => {
              setPage(0);
              setCategoryId(e.target.value);
            }}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700"
          >
            <option value="">All Categories</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </div>

        {error ? (
          <div className="p-6">
            <ErrorState message={error} onRetry={fetchTickets} />
          </div>
        ) : (
          <>
            <DataTable
              columns={columns}
              rows={data.content}
              loading={loading}
              emptyTitle="No tickets found"
              emptyDescription="No tickets match your current queue or filter selection."
              onRowClick={(row) => navigate(`${detailBasePath}/${row.id}`)}
            />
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
