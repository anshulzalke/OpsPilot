import apiClient from './apiClient';

export const userService = {
  async getProfile() {
    const { data } = await apiClient.get('/users/me');
    return data.data;
  },

  async updateProfile(payload) {
    const { data } = await apiClient.put('/users/me', payload);
    return data.data;
  },

  async changePassword(payload) {
    await apiClient.put('/users/me/password', payload);
  },

  async updateAvailability(available) {
    const { data } = await apiClient.patch('/users/me/availability', { available });
    return data.data;
  },
};
