import axios from 'axios';

const API_ORIGIN = (import.meta.env.VITE_API_ORIGIN || '').replace(/\/+$/, '');

export const resolveMediaUrl = (url) => {
  if (!url || typeof url !== 'string') return url;
  if (API_ORIGIN && url.startsWith('/uploads/')) {
    return `${API_ORIGIN}${url}`;
  }
  return url;
};

const rewriteRelativeUploads = (value) => {
  if (!API_ORIGIN || value == null) return value;
  if (typeof value === 'string') {
    return value.startsWith('/uploads/') ? `${API_ORIGIN}${value}` : value;
  }
  if (Array.isArray(value)) {
    return value.map(rewriteRelativeUploads);
  }
  if (typeof value === 'object') {
    const out = {};
    for (const [k, v] of Object.entries(value)) {
      out[k] = rewriteRelativeUploads(v);
    }
    return out;
  }
  return value;
};

const stripApiOriginFromUploads = (value) => {
  if (!API_ORIGIN || value == null || value instanceof FormData) return value;
  const uploadPrefix = `${API_ORIGIN}/uploads/`;
  if (typeof value === 'string') {
    return value.startsWith(uploadPrefix) ? value.slice(API_ORIGIN.length) : value;
  }
  if (Array.isArray(value)) {
    return value.map(stripApiOriginFromUploads);
  }
  if (typeof value === 'object') {
    const out = {};
    for (const [k, v] of Object.entries(value)) {
      out[k] = stripApiOriginFromUploads(v);
    }
    return out;
  }
  return value;
};

const httpClient = axios.create({
  baseURL: API_ORIGIN ? `${API_ORIGIN}/api` : '/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

httpClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    if (API_ORIGIN && config.data && !(config.data instanceof FormData)) {
      config.data = stripApiOriginFromUploads(config.data);
    }
    return config;
  },
  (error) => Promise.reject(error)
);

httpClient.interceptors.response.use(
  (response) => {
    if (API_ORIGIN && response?.data) {
      response.data = rewriteRelativeUploads(response.data);
    }
    return response;
  },
  (error) => {
    const status = error?.response?.status;
    const reqUrl = error?.config?.url || '';
    const isAuthAttempt = reqUrl.includes('/auth/login') || reqUrl.includes('/auth/register');
    if (status === 401 && !isAuthAttempt && localStorage.getItem('token')) {
      localStorage.removeItem('token');
      window.dispatchEvent(new Event('auth:expired'));
    }
    return Promise.reject(error);
  }
);

export default httpClient;
