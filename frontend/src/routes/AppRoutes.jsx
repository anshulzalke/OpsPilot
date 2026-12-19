import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { ROLES, getDefaultDashboardPath } from '../constants/roles';
import ProtectedRoute from './ProtectedRoute';
import RoleRoute from './RoleRoute';
import DashboardLayout from '../layouts/DashboardLayout';
import LoginPage from '../pages/auth/LoginPage';
import RegisterPage from '../pages/auth/RegisterPage';
import ProfileSettingsPage from '../pages/shared/ProfileSettingsPage';
import UserManagementPage from '../pages/admin/UserManagementPage';
import AuditLogsPage from '../pages/admin/AuditLogsPage';
import CategoryAndSkillManagementPage from '../pages/admin/CategoryAndSkillManagementPage';
import SlaAndEscalationPage from '../pages/admin/SlaAndEscalationPage';
import AnalyticsDashboardPage from '../pages/admin/AnalyticsDashboardPage';
import SystemSettingsPage from '../pages/admin/SystemSettingsPage';
import CreateTicketPage from '../pages/tickets/CreateTicketPage';
import TicketListPage from '../pages/tickets/TicketListPage';
import TicketDetailPage from '../pages/tickets/TicketDetailPage';
import {
  AdminDashboardPage,
  AgentDashboardPage,
  EmployeeDashboardPage,
} from '../pages/RoleDashboards';

function RootRedirect() {
  const { isAuthenticated, user, initializing } = useAuth();
  if (initializing) return null;
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  return <Navigate to={getDefaultDashboardPath(user.role)} replace />;
}

export default function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<RootRedirect />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<DashboardLayout />}>
          <Route path="/profile" element={<ProfileSettingsPage />} />

          {/* Employee Portal */}
          <Route element={<RoleRoute allowedRoles={[ROLES.EMPLOYEE]} />}>
            <Route path="/employee/dashboard" element={<EmployeeDashboardPage />} />
            <Route path="/employee/tickets/new" element={<CreateTicketPage />} />
            <Route
              path="/employee/tickets"
              element={
                <TicketListPage
                  title="My Support Tickets"
                  subtitle="Track status updates, replies, and attachments for your incidents."
                  detailBasePath="/employee/tickets"
                  showCreateButton
                />
              }
            />
            <Route path="/employee/tickets/:id" element={<TicketDetailPage />} />
          </Route>

          {/* Agent Portal */}
          <Route element={<RoleRoute allowedRoles={[ROLES.AGENT]} />}>
            <Route path="/agent/dashboard" element={<AgentDashboardPage />} />
            <Route
              path="/agent/queue"
              element={
                <TicketListPage
                  title="Assigned Ticket Queue"
                  subtitle="Tickets currently assigned to you for investigation and resolution."
                  detailBasePath="/agent/tickets"
                />
              }
            />
            <Route
              path="/agent/unassigned"
              element={
                <TicketListPage
                  title="Unassigned Eligible Queue"
                  subtitle="Claim unassigned tickets when auto-routing could not match an available agent."
                  scope="unassigned"
                  detailBasePath="/agent/tickets"
                  allowClaim
                />
              }
            />
            <Route path="/agent/tickets/:id" element={<TicketDetailPage />} />
          </Route>

          {/* Admin Portal */}
          <Route element={<RoleRoute allowedRoles={[ROLES.ADMIN]} />}>
            <Route path="/admin/overview" element={<AdminDashboardPage />} />
            <Route path="/admin/users" element={<UserManagementPage />} />
            <Route path="/admin/categories" element={<CategoryAndSkillManagementPage />} />
            <Route path="/admin/audit-logs" element={<AuditLogsPage />} />
            <Route
              path="/admin/tickets"
              element={
                <TicketListPage
                  title="All Support Tickets"
                  subtitle="Monitor service desk queues, assign tickets, and oversee resolutions."
                  detailBasePath="/admin/tickets"
                />
              }
            />
            <Route path="/admin/tickets/:id" element={<TicketDetailPage />} />
            <Route path="/admin/sla" element={<SlaAndEscalationPage />} />
            <Route path="/admin/analytics" element={<AnalyticsDashboardPage />} />
            <Route path="/admin/settings" element={<SystemSettingsPage />} />
          </Route>
        </Route>
      </Route>

      <Route path="*" element={<RootRedirect />} />
    </Routes>
  );
}
