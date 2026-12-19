import apiClient from './apiClient';

export const analyticsService = {
  async getDashboard(params = {}) {
    const { data } = await apiClient.get('/analytics/dashboard', { params });
    return data.data;
  },

  async getMyAgentPerformance() {
    const { data } = await apiClient.get('/analytics/agent-me');
    return data.data;
  },
};
