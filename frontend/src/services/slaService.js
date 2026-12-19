import apiClient from './apiClient';

export const slaService = {
  async listPolicies() {
    const { data } = await apiClient.get('/sla/policies');
    return data.data;
  },

  async updatePolicy(priority, payload) {
    const { data } = await apiClient.put(`/sla/policies/${priority}`, payload);
    return data.data;
  },

  async getTicketSla(ticketId) {
    const { data } = await apiClient.get(`/sla/tickets/${ticketId}`);
    return data.data;
  },

  async getSummary() {
    const { data } = await apiClient.get('/sla/summary');
    return data.data;
  },

  async listEscalationRules() {
    const { data } = await apiClient.get('/escalations/rules');
    return data.data;
  },

  async updateEscalationRule(level, payload) {
    const { data } = await apiClient.put(`/escalations/rules/${level}`, payload);
    return data.data;
  },

  async listEscalations(params = {}) {
    const { data } = await apiClient.get('/escalations', { params });
    return data.data;
  },
};
