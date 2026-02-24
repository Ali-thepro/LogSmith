import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { authService } from '@/lib/api/services/auth.service'
import { server } from '../../../mocks/server'
import { http, HttpResponse } from 'msw'

describe('authService', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  afterEach(() => {
    server.resetHandlers()
  })

  describe('register', () => {
    it('sends registration data to the API and returns response', async () => {
      const registerData = {
        email: 'test@example.com',
        password: 'password123',
        firstName: 'John',
        lastName: 'Doe',
        tenantName: 'My Organization',
      }

      server.use(
        http.post('/api/auth/register', async ({ request }) => {
          const body = (await request.json()) as Record<string, unknown>
          return HttpResponse.json({
            userId: 'new-user-id',
            email: body.email,
            tenantId: 'new-tenant-id',
            tenantName: body.tenantName,
            tenantAlias: 'my-organization',
            message: 'Registration successful',
          }, { status: 201 })
        })
      )

      const response = await authService.register(registerData)

      expect(response.userId).toBe('new-user-id')
      expect(response.email).toBe('test@example.com')
      expect(response.tenantId).toBe('new-tenant-id')
      expect(response.tenantName).toBe('My Organization')
      expect(response.tenantAlias).toBe('my-organization')
      expect(response.message).toBe('Registration successful')
    })

    it('throws error when API returns error', async () => {
      server.use(
        http.post('/api/auth/register', () => {
          return HttpResponse.json(
            { message: 'Email already exists' },
            { status: 400 }
          )
        })
      )

      const registerData = {
        email: 'existing@example.com',
        password: 'password123',
        firstName: 'John',
        lastName: 'Doe',
        tenantName: 'My Organization',
      }

      await expect(authService.register(registerData)).rejects.toThrow()
    })
  })
})
