import apiClient from './apiClient';

export const adminService = {
  async listUsers(params = {}) {
    const { data } = await apiClient.get('/admin/users', { params });
    return data.data;
  },

  async listAgents() {
    const { data } = await apiClient.get('/admin/agents');
    return data.data;
  },

  async createUser(payload) {
    const { data } = await apiClient.post('/admin/users', payload);
    return data.data;
  },

  async updateUser(id, payload) {
    const { data } = await apiClient.put(`/admin/users/${id}`, payload);
    return data.data;
  },

  async updateUserRole(id, role) {
    const { data } = await apiClient.patch(`/admin/users/${id}/role`, { role });
    return data.data;
  },

  async updateUserStatus(id, active) {
    const { data } = await apiClient.patch(`/admin/users/${id}/status`, { active });
    return data.data;
  },

  async listAuditLogs(params = {}) {
    const { data } = await apiClient.get('/admin/audit-logs', { params });
    return data.data;
  },

  async listSettings() {
    const { data } = await apiClient.get('/admin/settings');
    return data.data;
  },

  async updateSettings(settings) {
    const { data } = await apiClient.put('/admin/settings', { settings });
    return data.data;
  },
};
