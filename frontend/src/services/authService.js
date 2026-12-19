import apiClient from './apiClient';

export const authService = {
  async ensureCsrf() {
    await apiClient.get('/auth/csrf');
  },

  async login(payload) {
    const { data } = await apiClient.post('/auth/login', payload);
    return data.data;
  },

  async register(payload) {
    const { data } = await apiClient.post('/auth/register', payload);
    return data.data;
  },

  async refresh() {
    await this.ensureCsrf();
    const { data } = await apiClient.post('/auth/refresh');
    return data.data;
  },

  async logout() {
    await this.ensureCsrf();
    await apiClient.post('/auth/logout');
  },

  async me() {
    const { data } = await apiClient.get('/auth/me');
    return data.data;
  },
};
