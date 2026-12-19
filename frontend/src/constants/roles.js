export const ROLES = {
  ADMIN: 'ADMIN',
  AGENT: 'AGENT',
  EMPLOYEE: 'EMPLOYEE',
};

export function getDefaultDashboardPath(role) {
  switch (role) {
    case ROLES.ADMIN:
      return '/admin/overview';
    case ROLES.AGENT:
      return '/agent/dashboard';
    case ROLES.EMPLOYEE:
    default:
      return '/employee/dashboard';
  }
}
