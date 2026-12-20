import httpClient from '../../../shared/api/httpClient';

// Microservice: payment-service (:8083)
export const paymentApi = {
  getConfig: () => httpClient.get('/payment/config'),
  simulatePayment: (payload) => httpClient.post('/payment/simulate', payload),
  getAdminTransactions: () => httpClient.get('/admin/transactions'),
};
