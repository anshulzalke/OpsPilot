import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  CheckCircle2,
  Clock,
  FolderOpen,
  Layers,
  Plus,
  Ticket,
  Users,
  ClipboardList,
  ShieldCheck,
  ArrowRight,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ticketService } from '../services/ticketService';
import { analyticsService } from '../services/analyticsService';
import Card from '../components/ui/Card';
import Button from '../components/ui/Button';
import Badge from '../components/ui/Badge';
import { Skeleton } from '../components/ui/Skeleton';
import { PriorityBadge, StatusBadge } from '../components/tickets/TicketBadges';

function KpiCard({ label, value, icon: Icon, tone = 'blue', loading }) {
  const tones = {
    blue: 'bg-blue-50 text-blue-600',
    amber: 'bg-amber-50 text-amber-600',
    green: 'bg-emerald-50 text-emerald-600',
    slate: 'bg-slate-100 text-slate-700',
  };
  return (
    <Card>
      <div className="flex items-center justify-between">
        <div>
          <p className="text-xs font-medium text-slate-500 uppercase tracking-wider">{label}</p>
          {loading ? (
            <Skeleton className="h-8 w-14 mt-2" />
          ) : (
            <p className="text-2xl font-bold text-slate-900 mt-1">{value}</p>
          )}
        </div>
        <div className={`h-11 w-11 rounded-xl flex items-center justify-center ${tones[tone] || tones.blue}`}>
          <Icon className="h-5 w-5" />
        </div>
      </div>
    </Card>
  );
}

export function EmployeeDashboardPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [summary, setSummary] = useState(null);
  const [recent, setRecent] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      ticketService.getSummary(),
      ticketService.listTickets({ page: 0, size: 5 }),
    ])
      .then(([sum, list]) => {
        setSummary(sum);
        setRecent(list.content || []);
      })
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Welcome, {user?.fullName}</h1>
          <p className="text-sm text-slate-500 mt-1">Track your IT support requests and raise new incidents.</p>
        </div>
        <Link to="/employee/tickets/new">
          <Button>
            <Plus className="h-4 w-4" />
            Raise New Ticket
          </Button>
        </Link>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        <KpiCard label="Total Tickets" value={summary?.total ?? 0} icon={Ticket} tone="slate" loading={loading} />
        <KpiCard label="Open Tickets" value={summary?.open ?? 0} icon={FolderOpen} tone="blue" loading={loading} />
        <KpiCard label="In-Progress" value={summary?.inProgress ?? 0} icon={Clock} tone="amber" loading={loading} />
        <KpiCard label="Resolved" value={summary?.resolved ?? 0} icon={CheckCircle2} tone="green" loading={loading} />
      </div>

      <Card
        title="Recent Tickets"
        action={
          <Link to="/employee/tickets" className="text-xs font-semibold text-blue-600 hover:text-blue-700 inline-flex items-center gap-1">
            View All <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        }
        padding={false}
      >
        {loading ? (
          <div className="p-6 space-y-3">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
          </div>
        ) : recent.length === 0 ? (
          <div className="p-8 text-center text-sm text-slate-500">
            You have not submitted any tickets yet.
          </div>
        ) : (
          <ul className="divide-y divide-slate-100">
            {recent.map((t) => (
              <li
                key={t.id}
                onClick={() => navigate(`/employee/tickets/${t.id}`)}
                className="px-6 py-4 flex flex-wrap items-center justify-between gap-4 hover:bg-slate-50 cursor-pointer"
              >
                <div>
                  <span className="font-mono text-xs font-semibold text-blue-600">{t.ticketNumber}</span>
                  <p className="text-sm font-medium text-slate-900">{t.title}</p>
                  <p className="text-xs text-slate-500">{t.categoryName}</p>
                </div>
                <div className="flex items-center gap-2">
                  <PriorityBadge priority={t.priority} />
                  <StatusBadge status={t.status} />
                </div>
              </li>
            ))}
          </ul>
        )}
      </Card>
    </div>
  );
}

export function AgentDashboardPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [summary, setSummary] = useState(null);
  const [performance, setPerformance] = useState(null);
  const [recent, setRecent] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      ticketService.getSummary(),
      analyticsService.getMyAgentPerformance(),
      ticketService.listTickets({ page: 0, size: 5 }),
    ])
      .then(([sum, perf, list]) => {
        setSummary(sum);
        setPerformance(perf);
        setRecent(list.content || []);
      })
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Support Agent Workspace</h1>
          <p className="text-sm text-slate-500 mt-1">Signed in as {user?.fullName}</p>
        </div>
        <Badge tone={user?.agentAvailable ? 'green' : 'neutral'}>
          {user?.agentAvailable ? 'Queue Status: Available' : 'Queue Status: Offline'}
        </Badge>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        <KpiCard label="Assigned Total" value={summary?.total ?? 0} icon={Ticket} tone="slate" loading={loading} />
        <KpiCard label="Awaiting Start" value={summary?.open ?? 0} icon={FolderOpen} tone="blue" loading={loading} />
        <KpiCard label="In-Progress" value={summary?.inProgress ?? 0} icon={Clock} tone="amber" loading={loading} />
        <KpiCard label="Unassigned Queue" value={summary?.unassigned ?? 0} icon={Layers} tone="green" loading={loading} />
      </div>

      {performance && (
        <Card title="My Performance Summary" subtitle="Calculated from your resolved tickets and SLA records">
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 text-center">
            <div className="rounded-lg bg-slate-50 border border-slate-200 p-3">
              <p className="text-xs text-slate-500">SLA Compliance</p>
              <p className="text-xl font-bold text-emerald-700 mt-0.5">{performance.slaCompliancePercentage}%</p>
            </div>
            <div className="rounded-lg bg-slate-50 border border-slate-200 p-3">
              <p className="text-xs text-slate-500">Resolved / Closed</p>
              <p className="text-xl font-bold text-slate-900 mt-0.5">{performance.resolvedCount + performance.closedCount}</p>
            </div>
            <div className="rounded-lg bg-slate-50 border border-slate-200 p-3">
              <p className="text-xs text-slate-500">Avg First Response</p>
              <p className="text-xl font-bold text-slate-900 mt-0.5">{performance.avgResponseMinutes}m</p>
            </div>
            <div className="rounded-lg bg-slate-50 border border-slate-200 p-3">
              <p className="text-xs text-slate-500">Avg Resolution</p>
              <p className="text-xl font-bold text-slate-900 mt-0.5">{performance.avgResolutionMinutes}m</p>
            </div>
          </div>
        </Card>
      )}

      <Card
        title="My Active Queue"
        action={
          <Link to="/agent/queue" className="text-xs font-semibold text-blue-600 hover:text-blue-700 inline-flex items-center gap-1">
            Open Queue <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        }
        padding={false}
      >
        {loading ? (
          <div className="p-6 space-y-3">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
          </div>
        ) : recent.length === 0 ? (
          <div className="p-8 text-center text-sm text-slate-500">
            No tickets assigned to you right now. Check the Unassigned Queue to claim eligible tickets.
          </div>
        ) : (
          <ul className="divide-y divide-slate-100">
            {recent.map((t) => (
              <li
                key={t.id}
                onClick={() => navigate(`/agent/tickets/${t.id}`)}
                className="px-6 py-4 flex flex-wrap items-center justify-between gap-4 hover:bg-slate-50 cursor-pointer"
              >
                <div>
                  <span className="font-mono text-xs font-semibold text-blue-600">{t.ticketNumber}</span>
                  <p className="text-sm font-medium text-slate-900">{t.title}</p>
                  <p className="text-xs text-slate-500">Requester: {t.requesterName}</p>
                </div>
                <div className="flex items-center gap-2">
                  <PriorityBadge priority={t.priority} />
                  <StatusBadge status={t.status} />
                </div>
              </li>
            ))}
          </ul>
        )}
      </Card>
    </div>
  );
}

export function AdminDashboardPage() {
  const { user } = useAuth();
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    ticketService
      .getSummary()
      .then(setSummary)
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Administrator Overview</h1>
        <p className="text-sm text-slate-500 mt-1">Enterprise service desk operations, routing, and governance</p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        <KpiCard label="Total Tickets" value={summary?.total ?? 0} icon={Ticket} tone="slate" loading={loading} />
        <KpiCard label="Open / Assigned" value={summary?.open ?? 0} icon={FolderOpen} tone="blue" loading={loading} />
        <KpiCard label="In-Progress" value={summary?.inProgress ?? 0} icon={Clock} tone="amber" loading={loading} />
        <KpiCard label="Unassigned Queue" value={summary?.unassigned ?? 0} icon={Layers} tone="green" loading={loading} />
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
        <Link to="/admin/tickets" className="block group">
          <Card className="hover:border-blue-300 transition-colors h-full">
            <div className="flex items-center gap-3">
              <div className="h-10 w-10 rounded-lg bg-blue-50 text-blue-600 flex items-center justify-center">
                <Ticket className="h-5 w-5" />
              </div>
              <div>
                <h3 className="font-semibold text-slate-900 group-hover:text-blue-600">All Tickets</h3>
                <p className="text-xs text-slate-500">Assign, reassign &amp; oversee queues</p>
              </div>
            </div>
          </Card>
        </Link>

        <Link to="/admin/users" className="block group">
          <Card className="hover:border-blue-300 transition-colors h-full">
            <div className="flex items-center gap-3">
              <div className="h-10 w-10 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center">
                <Users className="h-5 w-5" />
              </div>
              <div>
                <h3 className="font-semibold text-slate-900 group-hover:text-blue-600">Users &amp; Agents</h3>
                <p className="text-xs text-slate-500">Manage roles, capacity &amp; access</p>
              </div>
            </div>
          </Card>
        </Link>

        <Link to="/admin/audit-logs" className="block group">
          <Card className="hover:border-blue-300 transition-colors h-full">
            <div className="flex items-center gap-3">
              <div className="h-10 w-10 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center">
                <ClipboardList className="h-5 w-5" />
              </div>
              <div>
                <h3 className="font-semibold text-slate-900 group-hover:text-blue-600">Audit Logs</h3>
                <p className="text-xs text-slate-500 truncate">{user?.email}</p>
              </div>
            </div>
          </Card>
        </Link>
      </div>

      <Card>
        <div className="flex items-center gap-3 text-sm text-slate-600">
          <ShieldCheck className="h-5 w-5 text-blue-600 shrink-0" />
          <span>
            SLA compliance charts and breach trends will be integrated in Phase 5 and Phase 6.
          </span>
        </div>
      </Card>
    </div>
  );
}

export function UpcomingPhasePage({ title, phase }) {
  return (
    <Card title={title} subtitle={`Scheduled for ${phase}`}>
      <p className="text-sm text-slate-600">
        This module is wired into the role-based navigation and will be implemented in {phase} alongside its backend APIs.
      </p>
    </Card>
  );
}
