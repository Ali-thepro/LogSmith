import { describe, it, expect, beforeEach } from 'vitest'
import { tenantService } from '@/lib/api/services/tenant.service'
import { server } from '../../../mocks/server'
import { http, HttpResponse } from 'msw'
import { mockTenants, mockTenant } from '../../../mocks/handlers'

describe('tenantService', () => {
  beforeEach(() => {
    // Reset handlers
  })

  describe('getUserTenants', () => {
    it('fetches the user tenants', async () => {
      const tenants = await tenantService.getUserTenants()

      expect(tenants).toEqual(mockTenants)
    })

    it('throws error when request fails', async () => {
      server.use(
        http.get('/api/users/me/tenants', () => {
          return new HttpResponse(null, { status: 500 })
        })
      )

      await expect(tenantService.getUserTenants()).rejects.toThrow()
    })

    it('returns array of tenants with expected properties', async () => {
      const tenants = await tenantService.getUserTenants()

      expect(Array.isArray(tenants)).toBe(true)
      expect(tenants.length).toBeGreaterThan(0)
      expect(tenants[0]).toHaveProperty('id')
      expect(tenants[0]).toHaveProperty('keycloakOrgId')
      expect(tenants[0]).toHaveProperty('name')
      expect(tenants[0]).toHaveProperty('alias')
      expect(tenants[0]).toHaveProperty('domains')
    })
  })

  describe('getCurrentTenant', () => {
    it('fetches the current tenant', async () => {
      const tenant = await tenantService.getCurrentTenant()

      expect(tenant).toEqual(mockTenant)
    })

    it('throws error when request fails', async () => {
      server.use(
        http.get('/api/tenants/current', () => {
          return new HttpResponse(null, { status: 500 })
        })
      )

      await expect(tenantService.getCurrentTenant()).rejects.toThrow()
    })
  })

  describe('getTenantById', () => {
    it('fetches a tenant by ID', async () => {
      const tenant = await tenantService.getTenantById('tenant-1')

      expect(tenant).toEqual(mockTenants[0])
    })

    it('throws error when tenant not found', async () => {
      await expect(
        tenantService.getTenantById('non-existent')
      ).rejects.toThrow()
    })

    it('returns tenant with expected properties', async () => {
      const tenant = await tenantService.getTenantById('tenant-1')

      expect(tenant).toHaveProperty('id')
      expect(tenant).toHaveProperty('keycloakOrgId')
      expect(tenant).toHaveProperty('name')
      expect(tenant).toHaveProperty('alias')
      expect(tenant).toHaveProperty('domains')
    })
  })
})
