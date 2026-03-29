import axios from 'axios'

let getToken: (() => string | null) | null = null
let getTenantId: (() => string | null) | null = null
let getPostgresTenantId: (() => string | null) | null = null

export function registerTokenGetter(getter: () => string | null) {
  getToken = getter
}

export function registerTenantGetter(getter: () => string | null) {
  getTenantId = getter
}

export function registerPostgresTenantGetter(getter: () => string | null) {
  getPostgresTenantId = getter
}

const apiClient = axios.create({
  baseURL: '/api',
  headers: {
    'Content-Type': 'application/json',
  },
})

apiClient.interceptors.request.use(
  (config) => {
    const token = getToken?.()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }

    const tenantId = getTenantId?.()
    if (tenantId) {
      config.headers['X-Tenant-Id'] = tenantId
    }

    const postgresTenantId = getPostgresTenantId?.()
    if (postgresTenantId) {
      config.headers['X-Postgres-Tenant-Id'] = postgresTenantId
    }

    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    // Handle 401 errors, token refresh is handled by react-oauth2-code-pkce
    // This handles edge cases
    if (error.response?.status === 401) {
      // Do nothing, can logout or clear tenant but doing nothing right now
    }
    return Promise.reject(error)
  }
)

export { apiClient }
