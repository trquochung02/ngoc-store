import httpClient from '../../../shared/api/httpClient';

// Microservice: order-service (:8086)
export const orderApi = {
  // Guest & Buyer checkout & tracking
  checkout: (payload) => httpClient.post('/orders/checkout', payload),
  getOrderStatus: (orderCode) => httpClient.get(`/orders/status/${orderCode}`),
  trackOrders: (queryString) => httpClient.get(`/orders/track?${queryString}`),
  getMyOrders: () => httpClient.get('/orders/my'),

  // Saler orders & revenue stats
  getSalerOrders: () => httpClient.get('/saler/orders'),
  updateSalerOrderShipping: (orderId, payload) =>
    httpClient.put(`/saler/orders/${orderId}/shipping`, payload),
  getSalerStatistics: () => httpClient.get('/saler/statistics'),

  // Admin platform orders & GMV dashboard
  getAdminOrders: () => httpClient.get('/admin/orders'),
  getAdminDashboard: () => httpClient.get('/admin/dashboard'),
};
