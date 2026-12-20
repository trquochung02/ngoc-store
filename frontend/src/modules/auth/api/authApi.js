import httpClient from '../../../shared/api/httpClient';

// Microservice: auth-service (:8081)
export const authApi = {
  login: (username, password) => httpClient.post('/auth/login', { username, password }),
  register: (payload) => httpClient.post('/auth/register', payload),
  getMe: () => httpClient.get('/auth/me'),
  updateProfile: (payload) => httpClient.put('/auth/profile', payload),
  changePassword: (payload) => httpClient.put('/auth/change-password', payload),

  // Public Saler shops directory
  getPublicSalers: () => httpClient.get('/products/salers'),

  // Saler bank & shop configuration
  updateSalerBankConfig: (payload) => httpClient.put('/saler/bank-config', payload),

  // Admin user governance & infrastructure monitoring
  getAdminUsers: () => httpClient.get('/admin/users'),
  toggleAdminUserStatus: (userId) => httpClient.put(`/admin/users/${userId}/toggle-status`),
  getAdminInfraStatus: () => httpClient.get('/admin/infra-status'),
  clearRedisCache: () => httpClient.post('/admin/cache/clear'),
};
