import { useCallback, useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { Plus, Search, UserCheck, UserX } from 'lucide-react';
import { adminService } from '../../services/adminService';
import { useToast } from '../../context/ToastContext';
import { useAuth } from '../../context/AuthContext';
import { ROLES } from '../../constants/roles';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import Badge from '../../components/ui/Badge';
import DataTable from '../../components/ui/DataTable';
import Pagination from '../../components/ui/Pagination';
import Modal from '../../components/ui/Modal';
import ConfirmDialog from '../../components/ui/ConfirmDialog';
import ErrorState from '../../components/ui/ErrorState';

const ROLE_TONE = {
  ADMIN: 'purple',
  AGENT: 'blue',
  EMPLOYEE: 'neutral',
};

export default function UserManagementPage() {
  const { user: currentUser } = useAuth();
  const { showToast } = useToast();
  const [data, setData] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [page, setPage] = useState(0);
  const [createOpen, setCreateOpen] = useState(false);
  const [statusTarget, setStatusTarget] = useState(null);
  const [statusSubmitting, setStatusSubmitting] = useState(false);

  const createForm = useForm({
    defaultValues: {
      fullName: '',
      email: '',
      password: '',
      role: ROLES.EMPLOYEE,
      department: '',
      jobTitle: '',
      agentAvailable: true,
      maxActiveTickets: 10,
    },
  });

  const watchedRole = createForm.watch('role');

  const fetchUsers = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await adminService.listUsers({
        page,
        size: 10,
        search: search || undefined,
        role: roleFilter || undefined,
      });
      setData(res);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load user directory');
    } finally {
      setLoading(false);
    }
  }, [page, search, roleFilter]);

  useEffect(() => {
    fetchUsers();
  }, [fetchUsers]);

  const handleCreateUser = async (values) => {
    try {
      await adminService.createUser({
        ...values,
        maxActiveTickets: Number(values.maxActiveTickets) || 10,
      });
      showToast({ type: 'success', title: 'User created', message: `${values.email} added as ${values.role}` });
      setCreateOpen(false);
      createForm.reset();
      fetchUsers();
    } catch (err) {
      showToast({ type: 'error', title: 'Creation failed', message: err.response?.data?.message || 'Could not create user' });
    }
  };

  const handleRoleChange = async (targetUser, nextRole) => {
    if (targetUser.role === nextRole) return;
    try {
      await adminService.updateUserRole(targetUser.id, nextRole);
      showToast({ type: 'success', title: 'Role updated', message: `${targetUser.fullName} is now ${nextRole}` });
      fetchUsers();
    } catch (err) {
      showToast({ type: 'error', title: 'Role update failed', message: err.response?.data?.message || 'Action rejected' });
    }
  };

  const handleStatusConfirm = async () => {
    if (!statusTarget) return;
    setStatusSubmitting(true);
    try {
      await adminService.updateUserStatus(statusTarget.id, !statusTarget.active);
      showToast({
        type: 'success',
        title: statusTarget.active ? 'User deactivated' : 'User activated',
        message: statusTarget.email,
      });
      setStatusTarget(null);
      fetchUsers();
    } catch (err) {
      showToast({ type: 'error', title: 'Status update failed', message: err.response?.data?.message || 'Action rejected' });
    } finally {
      setStatusSubmitting(false);
    }
  };

  const columns = [
    {
      key: 'fullName',
      header: 'User',
      render: (row) => (
        <div>
          <p className="font-semibold text-slate-900">{row.fullName}</p>
          <p className="text-xs text-slate-500">{row.email}</p>
        </div>
      ),
    },
    {
      key: 'department',
      header: 'Department / Title',
      render: (row) => (
        <div className="text-xs">
          <p className="text-slate-800 font-medium">{row.department || '—'}</p>
          <p className="text-slate-500">{row.jobTitle || '—'}</p>
        </div>
      ),
    },
    {
      key: 'role',
      header: 'Role',
      render: (row) => (
        <div className="flex items-center gap-2">
          <Badge tone={ROLE_TONE[row.role]}>{row.role}</Badge>
          {row.id !== currentUser?.id && (
            <select
              aria-label={`Change role for ${row.fullName}`}
              value={row.role}
              onChange={(e) => handleRoleChange(row, e.target.value)}
              className="rounded border border-slate-200 bg-white px-2 py-1 text-xs text-slate-700 focus:border-blue-500 focus:outline-none"
            >
              <option value={ROLES.EMPLOYEE}>EMPLOYEE</option>
              <option value={ROLES.AGENT}>AGENT</option>
              <option value={ROLES.ADMIN}>ADMIN</option>
            </select>
          )}
        </div>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => (
        <div className="flex flex-col gap-1">
          <Badge tone={row.active ? 'green' : 'red'}>{row.active ? 'Active' : 'Inactive'}</Badge>
          {row.role === ROLES.AGENT && (
            <span className="text-[11px] text-slate-500">
              {row.agentAvailable ? 'Queue: Available' : 'Queue: Offline'} (Cap {row.maxActiveTickets})
            </span>
          )}
        </div>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      render: (row) =>
        row.id === currentUser?.id ? (
          <span className="text-xs text-slate-400">Current session</span>
        ) : (
          <Button
            variant="secondary"
            size="sm"
            onClick={() => setStatusTarget(row)}
          >
            {row.active ? (
              <>
                <UserX className="h-3.5 w-3.5 text-red-600" />
                Deactivate
              </>
            ) : (
              <>
                <UserCheck className="h-3.5 w-3.5 text-emerald-600" />
                Activate
              </>
            )}
          </Button>
        ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Users &amp; Agents</h1>
          <p className="text-sm text-slate-500 mt-1">
            Provision accounts, manage support agent capacity, and govern role permissions.
          </p>
        </div>
        <Button onClick={() => setCreateOpen(true)}>
          <Plus className="h-4 w-4" />
          Add User / Agent
        </Button>
      </div>

      <Card padding={false}>
        <div className="p-4 border-b border-slate-100 flex flex-wrap items-center gap-3">
          <div className="relative flex-1 min-w-[220px]">
            <Search className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              placeholder="Search name, email, or department..."
              value={search}
              onChange={(e) => {
                setPage(0);
                setSearch(e.target.value);
              }}
              className="w-full rounded-lg border border-slate-300 pl-9 pr-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
            />
          </div>
          <select
            value={roleFilter}
            onChange={(e) => {
              setPage(0);
              setRoleFilter(e.target.value);
            }}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 focus:border-blue-500 focus:outline-none"
          >
            <option value="">All Roles</option>
            <option value={ROLES.ADMIN}>ADMIN</option>
            <option value={ROLES.AGENT}>AGENT</option>
            <option value={ROLES.EMPLOYEE}>EMPLOYEE</option>
          </select>
        </div>

        {error ? (
          <div className="p-6">
            <ErrorState message={error} onRetry={fetchUsers} />
          </div>
        ) : (
          <>
            <DataTable
              columns={columns}
              rows={data.content}
              loading={loading}
              emptyTitle="No matching users"
              emptyDescription="Adjust your search or role filters, or create a new account."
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

      <Modal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Provision New Account"
        subtitle="Create an Employee, Support Agent, or Administrator account"
      >
        <form onSubmit={createForm.handleSubmit(handleCreateUser)} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Full Name</label>
            <input
              type="text"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              {...createForm.register('fullName', { required: 'Full name is required' })}
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Email</label>
            <input
              type="email"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              {...createForm.register('email', { required: 'Email is required' })}
            />
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Temporary Password</label>
              <input
                type="password"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                {...createForm.register('password', { required: 'Password required', minLength: 8 })}
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Role</label>
              <select
                className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                {...createForm.register('role')}
              >
                <option value={ROLES.EMPLOYEE}>EMPLOYEE</option>
                <option value={ROLES.AGENT}>AGENT</option>
                <option value={ROLES.ADMIN}>ADMIN</option>
              </select>
            </div>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Department</label>
              <input
                type="text"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                {...createForm.register('department')}
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Job Title</label>
              <input
                type="text"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                {...createForm.register('jobTitle')}
              />
            </div>
          </div>
          {watchedRole === ROLES.AGENT && (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 rounded-lg bg-slate-50 border border-slate-200 p-3">
              <label className="flex items-center gap-2 text-xs font-medium text-slate-700">
                <input type="checkbox" {...createForm.register('agentAvailable')} />
                Available for auto-assignment
              </label>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Max Active Tickets</label>
                <input
                  type="number"
                  min={1}
                  max={50}
                  className="w-full rounded border border-slate-300 px-2.5 py-1.5 text-sm"
                  {...createForm.register('maxActiveTickets')}
                />
              </div>
            </div>
          )}
          <div className="flex justify-end gap-3 pt-2">
            <Button variant="secondary" onClick={() => setCreateOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={createForm.formState.isSubmitting}>
              Create Account
            </Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(statusTarget)}
        onClose={() => setStatusTarget(null)}
        onConfirm={handleStatusConfirm}
        loading={statusSubmitting}
        variant={statusTarget?.active ? 'danger' : 'primary'}
        title={statusTarget?.active ? 'Deactivate User Account' : 'Activate User Account'}
        confirmLabel={statusTarget?.active ? 'Deactivate' : 'Activate'}
        message={
          statusTarget?.active
            ? `Deactivating ${statusTarget?.fullName} (${statusTarget?.email}) will immediately revoke active sessions and prevent login.`
            : `Restore access for ${statusTarget?.fullName} (${statusTarget?.email})?`
        }
      />
    </div>
  );
}
