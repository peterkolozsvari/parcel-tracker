const BASE_URL = 'http://localhost:8080/api';

export const API_ENDPOINTS = {
  assistant: `${BASE_URL}/assistant`,
  adminUsers: `${BASE_URL}/admin/users`,
  users: `${BASE_URL}/users`,
  publicTracking: `${BASE_URL}/tracking`,
  shipments: `${BASE_URL}/shipments`,
  login: `${BASE_URL}/auth/login`,
  logout: `${BASE_URL}/auth/logout`,
  csrf: `${BASE_URL}/auth/csrf`,
  currentUser: `${BASE_URL}/auth/me`,
} as const;
