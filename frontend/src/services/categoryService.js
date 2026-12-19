import apiClient from './apiClient';

export const categoryService = {
  async listActive() {
    const { data } = await apiClient.get('/categories');
    return data.data;
  },

  async listAll() {
    const { data } = await apiClient.get('/categories/all');
    return data.data;
  },

  async create(payload) {
    const { data } = await apiClient.post('/categories', payload);
    return data.data;
  },

  async update(id, payload) {
    const { data } = await apiClient.put(`/categories/${id}`, payload);
    return data.data;
  },
};
