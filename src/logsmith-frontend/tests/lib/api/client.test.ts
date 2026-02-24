import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { apiClient, registerTokenGetter, registerTenantGetter } from '@/lib/api/client'
import { server } from '../../mocks/server'
import { http, HttpResponse } from 'msw'

describe('apiClient', () => {
  beforeEach(() => {
    // Reset getters before each test
    registerTokenGetter(() => null)
    registerTenantGetter(() => null)
  })

  afterEach(() => {
    vi.clearAllMocks()
  })

  it('makes requests to /api base URL', async () => {
    const response = await apiClient.get('/users/me')
    expect(response.status).toBe(200)
  })

  it('adds Authorization header when token is available', async () => {
    let authHeader: string | null = null

    server.use(
      http.get('/api/users/me', ({ request }) => {
        authHeader = request.headers.get('authorization')
        return HttpResponse.json({ id: 'user-123' })
      })
    )

    registerTokenGetter(() => 'test-token')

    await apiClient.get('/users/me')

    expect(authHeader).toBe('Bearer test-token')
  })

  it('adds X-Tenant-Id header when tenant is available', async () => {
    let tenantHeader: string | null = null

    server.use(
      http.get('/api/users/me', ({ request }) => {
        tenantHeader = request.headers.get('x-tenant-id')
        return HttpResponse.json({ id: 'user-123' })
      })
    )

    registerTenantGetter(() => 'tenant-org-id')

    await apiClient.get('/users/me')

    expect(tenantHeader).toBe('tenant-org-id')
  })

  it('adds both Authorization and X-Tenant-Id headers when both available', async () => {
    let authHeader: string | null = null
    let tenantHeader: string | null = null

    server.use(
      http.get('/api/users/me', ({ request }) => {
        authHeader = request.headers.get('authorization')
        tenantHeader = request.headers.get('x-tenant-id')
        return HttpResponse.json({ id: 'user-123' })
      })
    )

    registerTokenGetter(() => 'test-token')
    registerTenantGetter(() => 'tenant-org-id')

    await apiClient.get('/users/me')

    expect(authHeader).toBe('Bearer test-token')
    expect(tenantHeader).toBe('tenant-org-id')
  })

  it('does not add Authorization header when no token', async () => {
    let authHeader: string | null = null

    server.use(
      http.get('/api/users/me', ({ request }) => {
        authHeader = request.headers.get('authorization')
        return HttpResponse.json({ id: 'user-123' })
      })
    )

    await apiClient.get('/users/me')

    expect(authHeader).toBeNull()
  })

  it('does not add X-Tenant-Id header when no tenant', async () => {
    let tenantHeader: string | null = null

    server.use(
      http.get('/api/users/me', ({ request }) => {
        tenantHeader = request.headers.get('x-tenant-id')
        return HttpResponse.json({ id: 'user-123' })
      })
    )

    await apiClient.get('/users/me')

    expect(tenantHeader).toBeNull()
  })

  it('sets Content-Type to application/json', async () => {
    let contentTypeHeader: string | null = null

    server.use(
      http.post('/api/auth/register', ({ request }) => {
        contentTypeHeader = request.headers.get('content-type')
        return HttpResponse.json({ id: 'user-123' })
      })
    )

    await apiClient.post('/auth/register', { email: 'test@example.com' })

    expect(contentTypeHeader).toContain('application/json')
  })

  it('handles 401 errors', async () => {
    server.use(
      http.get('/api/users/me', () => {
        return new HttpResponse(null, { status: 401 })
      })
    )

    await expect(apiClient.get('/users/me')).rejects.toThrow()
  })

  it('handles 500 errors', async () => {
    server.use(
      http.get('/api/users/me', () => {
        return new HttpResponse(null, { status: 500 })
      })
    )

    await expect(apiClient.get('/users/me')).rejects.toThrow()
  })
})
