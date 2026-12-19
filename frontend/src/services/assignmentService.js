import apiClient from './apiClient';

export const assignmentService = {
  async autoAssign(ticketId) {
    const { data } = await apiClient.post(`/assignments/tickets/${ticketId}/auto-assign`);
    return data.data;
  },

  async manualAssign(ticketId, payload) {
    const { data } = await apiClient.post(`/assignments/tickets/${ticketId}/assign`, payload);
    return data.data;
  },

  async claimTicket(ticketId) {
    const { data } = await apiClient.post(`/assignments/tickets/${ticketId}/claim`);
    return data.data;
  },

  async getHistory(ticketId) {
    const { data } = await apiClient.get(`/assignments/tickets/${ticketId}`);
    return data.data;
  },

  async listAgentSkills() {
    const { data } = await apiClient.get('/assignments/agents/skills');
    return data.data;
  },

  async updateAgentSkills(agentId, skills) {
    const { data } = await apiClient.put(`/assignments/agents/${agentId}/skills`, { skills });
    return data.data;
  },
};
