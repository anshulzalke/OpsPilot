import apiClient from './apiClient';

export const ticketService = {
  async createTicket(payload) {
    const { data } = await apiClient.post('/tickets', payload);
    return data.data;
  },

  async listTickets(params = {}) {
    const { data } = await apiClient.get('/tickets', { params });
    return data.data;
  },

  async getSummary() {
    const { data } = await apiClient.get('/tickets/summary');
    return data.data;
  },

  async getTicket(id) {
    const { data } = await apiClient.get(`/tickets/${id}`);
    return data.data;
  },

  async transitionStatus(id, payload) {
    const { data } = await apiClient.patch(`/tickets/${id}/status`, payload);
    return data.data;
  },

  async getStatusHistory(id) {
    const { data } = await apiClient.get(`/tickets/${id}/history`);
    return data.data;
  },

  async listComments(ticketId) {
    const { data } = await apiClient.get(`/tickets/${ticketId}/comments`);
    return data.data;
  },

  async addComment(ticketId, payload) {
    const { data } = await apiClient.post(`/tickets/${ticketId}/comments`, payload);
    return data.data;
  },

  async listAttachments(ticketId) {
    const { data } = await apiClient.get(`/tickets/${ticketId}/attachments`);
    return data.data;
  },

  async uploadAttachment(ticketId, file) {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await apiClient.post(`/tickets/${ticketId}/attachments`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data.data;
  },

  async downloadAttachment(ticketId, attachmentId, filename) {
    const response = await apiClient.get(`/tickets/${ticketId}/attachments/${attachmentId}/download`, {
      responseType: 'blob',
    });
    const url = window.URL.createObjectURL(new Blob([response.data]));
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', filename);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },
};
