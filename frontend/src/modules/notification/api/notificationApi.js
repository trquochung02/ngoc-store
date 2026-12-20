import httpClient from '../../../shared/api/httpClient';

// Microservice: notification-service (:8085)
export const notificationApi = {
  getHealth: () => httpClient.get('/notifications/health'),
  getRecentEvents: (limit = 10) => httpClient.get(`/notifications/recent?limit=${limit}`),
};
