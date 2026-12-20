import httpClient from '../../../shared/api/httpClient';

// Microservice: media-service (:8084)
export const mediaApi = {
  uploadFile: (file) => {
    const formData = new FormData();
    formData.append('file', file);
    return httpClient.post('/files/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  getHealth: () => httpClient.get('/files/health'),
};
