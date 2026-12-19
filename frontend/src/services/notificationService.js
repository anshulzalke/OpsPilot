import apiClient from './apiClient';

export const notificationService = {
  async list(params = {}) {
    const { data } = await apiClient.get('/notifications', { params });
    return data.data;
  },

  async unreadCount() {
    const { data } = await apiClient.get('/notifications/unread-count');
    return data.data?.unreadCount ?? 0;
  },

  async markAsRead(id) {
    const { data } = await apiClient.patch(`/notifications/${id}/read`);
    return data.data;
  },

  async markAllAsRead() {
    await apiClient.patch('/notifications/read-all');
  },
};
