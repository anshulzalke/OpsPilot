import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard,
  Ticket,
  PlusCircle,
  Users,
  ShieldAlert,
  ClipboardList,
  Settings,
  X,
  Headphones,
  Layers,
  BarChart3,
  Clock,
  Tag,
} from 'lucide-react';
import { ROLES } from '../constants/roles';

function getNavItems(role) {
  if (role === ROLES.ADMIN) {
    return [
      { to: '/admin/overview', label: 'Admin Overview', icon: LayoutDashboard },
      { to: '/admin/tickets', label: 'All Tickets', icon: Ticket },
      { to: '/admin/users', label: 'Users & Agents', icon: Users },
      { to: '/admin/categories', label: 'Categories & Skills', icon: Tag },
      { to: '/admin/audit-logs', label: 'Audit Logs', icon: ClipboardList },
      { to: '/admin/sla', label: 'SLA & Escalations', icon: Clock },
      { to: '/admin/analytics', label: 'Analytics', icon: BarChart3 },
      { to: '/admin/settings', label: 'System Settings', icon: Settings },
      { to: '/profile', label: 'Profile Settings', icon: Settings },
    ];
  }
  if (role === ROLES.AGENT) {
    return [
      { to: '/agent/dashboard', label: 'Agent Dashboard', icon: LayoutDashboard },
      { to: '/agent/queue', label: 'Assigned Queue', icon: Headphones },
      { to: '/agent/unassigned', label: 'Unassigned Queue', icon: Layers },
      { to: '/profile', label: 'Profile & Availability', icon: Settings },
    ];
  }
  return [
    { to: '/employee/dashboard', label: 'My Dashboard', icon: LayoutDashboard },
    { to: '/employee/tickets/new', label: 'Raise New Ticket', icon: PlusCircle },
    { to: '/employee/tickets', label: 'My Tickets', icon: Ticket },
    { to: '/profile', label: 'Profile Settings', icon: Settings },
  ];
}

export default function Sidebar({ role, open, onClose }) {
  const items = getNavItems(role);

  return (
    <>
      {open && (
        <div
          className="fixed inset-0 z-30 bg-slate-900/50 lg:hidden"
          onClick={onClose}
          aria-hidden="true"
        />
      )}

      <aside
        className={`fixed inset-y-0 left-0 z-40 w-64 bg-slate-900 text-slate-200 flex flex-col border-r border-slate-800 transform transition-transform duration-200 lg:translate-x-0 lg:static lg:inset-auto ${
          open ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="h-16 px-5 flex items-center justify-between border-b border-slate-800">
          <div className="flex items-center gap-3">
            <div className="h-9 w-9 rounded-lg bg-blue-600 flex items-center justify-center font-bold text-white shadow-sm">
              OP
            </div>
            <div>
              <span className="text-base font-semibold text-white tracking-tight block leading-tight">
                OpsPilot
              </span>
              <span className="text-[11px] text-slate-400 block">ITSM Platform</span>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="lg:hidden text-slate-400 hover:text-white p-1"
            aria-label="Close navigation"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="px-4 pt-5 pb-2">
          <p className="px-3 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
            {role} Portal
          </p>
        </div>

        <nav className="flex-1 px-3 space-y-1 overflow-y-auto">
          {items.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                onClick={onClose}
                className={({ isActive }) =>
                  `flex items-center justify-between rounded-lg px-3 py-2.5 text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-blue-600 text-white shadow-xs'
                      : 'text-slate-300 hover:bg-slate-800/80 hover:text-white'
                  }`
                }
              >
                <span className="flex items-center gap-3">
                  <Icon className="h-4 w-4 shrink-0" />
                  <span>{item.label}</span>
                </span>
                {item.badge && (
                  <span className="rounded bg-slate-800 px-1.5 py-0.5 text-[10px] font-semibold text-slate-400">
                    {item.badge}
                  </span>
                )}
              </NavLink>
            );
          })}
        </nav>

        <div className="p-4 border-t border-slate-800">
          <div className="rounded-lg bg-slate-800/60 p-3 flex items-center gap-2.5">
            <ShieldAlert className="h-4 w-4 text-blue-400 shrink-0" />
            <div className="text-xs">
              <p className="font-medium text-slate-200">Enterprise Security</p>
              <p className="text-[11px] text-slate-400">RBAC &amp; Audit Enabled</p>
            </div>
          </div>
        </div>
      </aside>
    </>
  );
}
