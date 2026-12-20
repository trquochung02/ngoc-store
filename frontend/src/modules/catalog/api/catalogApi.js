import httpClient from '../../../shared/api/httpClient';

// Microservice: catalog-service (:8082)
export const catalogApi = {
  // Public catalog & categories
  getProducts: (queryString = '') =>
    httpClient.get(queryString ? `/products?${queryString}` : '/products'),
  getProductById: (id) => httpClient.get(`/products/${id}`),
  getCategories: () => httpClient.get('/categories'),

  // Admin category CRUD
  createCategory: (payload) => httpClient.post('/categories', payload),
  updateCategory: (id, payload) => httpClient.put(`/categories/${id}`, payload),
  deleteCategory: (id) => httpClient.delete(`/categories/${id}`),

  // Saler product management
  getSalerProducts: () => httpClient.get('/saler/products'),
  createSalerProduct: (payload) => httpClient.post('/saler/products', payload),
  updateSalerProduct: (id, payload) => httpClient.put(`/saler/products/${id}`, payload),
  deleteSalerProduct: (id) => httpClient.delete(`/saler/products/${id}`),

  // Admin product moderation
  getAdminProducts: () => httpClient.get('/admin/products'),
  updateAdminProductStatus: (productId, status) =>
    httpClient.put(`/admin/products/${productId}/status`, { status }),
  deleteAdminProduct: (productId) => httpClient.delete(`/admin/products/${productId}`),
};
