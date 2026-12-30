const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '';
const TOKEN_KEY = 'skillswap_jwt';

export function getStoredToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

export class ApiError extends Error {
  constructor(status, message, validationErrors = null) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.validationErrors = validationErrors;
  }
}

export async function apiRequest(path, { method = 'GET', body, auth = true } = {}) {
  const headers = {};
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (auth) {
    const token = getStoredToken();
    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }
  }

  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (res.status === 204) {
    return null;
  }

  const contentType = res.headers.get('content-type') || '';
  const data = contentType.includes('application/json') ? await res.json() : null;

  if (!res.ok) {
    const message = data?.message || `Request failed (${res.status})`;
    throw new ApiError(res.status, message, data?.validationErrors || null);
  }

  return data;
}

export const api = {
  // Auth
  register: (payload) => apiRequest('/api/auth/register', { method: 'POST', body: payload, auth: false }),
  login: (payload) => apiRequest('/api/auth/login', { method: 'POST', body: payload, auth: false }),

  // Users
  getMe: () => apiRequest('/api/users/me'),
  updateMe: (payload) => apiRequest('/api/users/me', { method: 'PUT', body: payload }),

  // Skills & UserSkills
  listSkills: () => apiRequest('/api/skills'),
  createSkill: (payload) => apiRequest('/api/skills', { method: 'POST', body: payload }),
  getMySkills: () => apiRequest('/api/user-skills/me'),
  addUserSkill: (payload) => apiRequest('/api/user-skills', { method: 'POST', body: payload }),
  updateUserSkill: (id, payload) => apiRequest(`/api/user-skills/${id}`, { method: 'PUT', body: payload }),
  deleteUserSkill: (id) => apiRequest(`/api/user-skills/${id}`, { method: 'DELETE' }),

  // Matches
  getMatches: () => apiRequest('/api/matches'),

  // Swaps
  createSwap: (payload) => apiRequest('/api/swaps', { method: 'POST', body: payload }),
  getMySwaps: () => apiRequest('/api/swaps/me'),
  updateSwapStatus: (id, status) => apiRequest(`/api/swaps/${id}/status`, { method: 'PATCH', body: { status } }),

  // Sessions
  getSessions: (swapId) => apiRequest(`/api/swaps/${swapId}/sessions`),
  scheduleSession: (swapId, payload) =>
    apiRequest(`/api/swaps/${swapId}/sessions`, { method: 'POST', body: payload }),

  // Reviews
  submitReview: (swapId, payload) =>
    apiRequest(`/api/swaps/${swapId}/reviews`, { method: 'POST', body: payload }),
  getUserReviews: (userId) => apiRequest(`/api/users/${userId}/reviews`),
};
