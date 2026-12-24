const USER_API = import.meta.env.VITE_API_URL_USER ?? (import.meta.env.DEV ? 'http://localhost:8081' : '')
const PRODUCT_API = import.meta.env.VITE_API_URL_PRODUCT ?? (import.meta.env.DEV ? 'http://localhost:8082' : '')
const ORDER_API = import.meta.env.VITE_API_URL_ORDER ?? (import.meta.env.DEV ? 'http://localhost:8083' : '')

async function request(baseUrl, path, options = {}) {
  const token = localStorage.getItem('token')
  const headers = {
    ...(options.body ? { 'Content-Type': 'application/json' } : {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(options.headers || {}),
  }

  const response = await fetch(`${baseUrl}${path}`, { ...options, headers })
  let data = null

  if (response.status !== 204) {
    const text = await response.text()
    if (text) {
      try {
        data = JSON.parse(text)
      } catch {
        data = null
      }
    }
  }

  if (!response.ok) {
    throw new Error(data?.message || `Request failed with status ${response.status}`)
  }
  return data
}

export const authApi = {
  register: (payload) => request(USER_API, '/api/auth/register', {
    method: 'POST',
    body: JSON.stringify(payload),
  }),
  login: (payload) => request(USER_API, '/api/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload),
  }),
  getMe: () => request(USER_API, '/api/users/me'),
}

export const productApi = {
  getAll: () => request(PRODUCT_API, '/api/products'),
  getById: (id) => request(PRODUCT_API, `/api/products/${id}`),
  create: (payload) => request(PRODUCT_API, '/api/products', {
    method: 'POST',
    body: JSON.stringify(payload),
  }),
  update: (id, payload) => request(PRODUCT_API, `/api/products/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  }),
  delete: (id) => request(PRODUCT_API, `/api/products/${id}`, { method: 'DELETE' }),
}

export const orderApi = {
  place: (payload) => request(ORDER_API, '/api/orders', {
    method: 'POST',
    body: JSON.stringify(payload),
  }),
  getMyOrders: () => request(ORDER_API, '/api/orders/my-orders'),
  getAll: () => request(ORDER_API, '/api/orders'),
  getById: (id) => request(ORDER_API, `/api/orders/${id}`),
  cancel: (id) => request(ORDER_API, `/api/orders/${id}/cancel`, { method: 'PUT' }),
  delete: (id) => request(ORDER_API, `/api/orders/${id}`, { method: 'DELETE' }),
}
