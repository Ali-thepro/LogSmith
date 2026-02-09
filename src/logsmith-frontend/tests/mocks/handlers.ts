import { http, HttpResponse } from 'msw'
import type { User, Tenant, InvitationResponse } from '@/types'

// Mock user data
export const mockUser: User = {
  id: 'user-123',
  email: 'test@example.com',
  displayName: 'Test User',
  firstName: 'Test',
  lastName: 'User',
  tenants: [
    { id: 'tenant-1', name: 'Tenant One', alias: 'tenant-one' },
    { id: 'tenant-2', name: 'Tenant Two', alias: 'tenant-two' },
  ],
  isActive: true,
}

export const mockMembers: User[] = [
  mockUser,
  {
    id: 'user-456',
    email: 'jane@example.com',
    displayName: 'Jane Doe',
    firstName: 'Jane',
    lastName: 'Doe',
    tenants: [{ id: 'tenant-1', name: 'Tenant One', alias: 'tenant-one' }],
    isActive: true,
  },
]

// Mock tenant data
export const mockTenant: Tenant = {
  id: 'tenant-1',
  keycloakOrgId: 'org-123',
  name: 'Tenant One',
  alias: 'tenant-one',
  domains: ['tenant-one.example.com'],
}

export const mockTenants: Tenant[] = [
  {
    id: 'tenant-1',
    keycloakOrgId: 'org-123',
    name: 'Tenant One',
    alias: 'tenant-one',
    domains: ['tenant-one.example.com'],
  },
  {
    id: 'tenant-2',
    keycloakOrgId: 'org-456',
    name: 'Tenant Two',
    alias: 'tenant-two',
    domains: ['tenant-two.example.com'],
  },
]

export const mockInvitations: InvitationResponse[] = [
  {
    id: 'inv-1',
    tenantId: 'tenant-1',
    email: 'invited@example.com',
    firstName: 'Invited',
    lastName: 'User',
    sentDate: '2026-01-15T10:00:00Z',
    expiresAt: '2026-02-15T10:00:00Z',
    status: 'PENDING',
    inviteLink: 'https://example.com/invite/abc123',
  },
]

export const handlers = [
  // Get current user
  http.get('/api/users/me', () => {
    return HttpResponse.json(mockUser)
  }),

  // Get user's tenants
  http.get('/api/users/me/tenants', () => {
    return HttpResponse.json(mockTenants)
  }),

  // Get current tenant
  http.get('/api/tenants/current', () => {
    return HttpResponse.json(mockTenant)
  }),

  // Get tenant by ID
  http.get('/api/tenants/:id', ({ params }) => {
    const tenant = mockTenants.find((t) => t.id === params.id)
    if (tenant) {
      return HttpResponse.json(tenant)
    }
    return new HttpResponse(null, { status: 404 })
  }),

  // Update tenant
  http.put('/api/tenants/:id', async ({ params, request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const tenant = mockTenants.find((t) => t.id === params.id)
    if (!tenant) {
      return new HttpResponse(null, { status: 404 })
    }
    return HttpResponse.json({
      ...tenant,
      name: (body.name as string) ?? tenant.name,
      domains: (body.domains as string[]) ?? tenant.domains,
    })
  }),

  // Delete tenant
  http.delete('/api/tenants/:id', () => {
    return new HttpResponse(null, { status: 204 })
  }),

  // Invite user to tenant
  http.post('/api/tenants/:tenantId/invite', () => {
    return HttpResponse.json('Invitation sent', { status: 201 })
  }),

  // Get invitations for tenant
  http.get('/api/tenants/:tenantId/invitations', () => {
    return HttpResponse.json(mockInvitations)
  }),

  // Cancel invitation
  http.delete('/api/tenants/:tenantId/invitations/:invitationId', () => {
    return new HttpResponse(null, { status: 204 })
  }),

  // Resend invitation
  http.post('/api/tenants/:tenantId/invitations/:invitationId/resend', () => {
    return new HttpResponse(null, { status: 200 })
  }),

  // Remove member
  http.delete('/api/tenants/:tenantId/members/:userId', () => {
    return new HttpResponse(null, { status: 204 })
  }),

  // Get users in tenant
  http.get('/api/users', () => {
    return HttpResponse.json(mockMembers)
  }),

  // Get user by ID
  http.get('/api/users/:id', ({ params }) => {
    const user = mockMembers.find((u) => u.id === params.id)
    if (user) {
      return HttpResponse.json(user)
    }
    return new HttpResponse(null, { status: 404 })
  }),

  // Get user's tenants by user ID
  http.get('/api/users/:id/tenants', () => {
    return HttpResponse.json(mockTenants)
  }),

  // Update user
  http.put('/api/users/:id', async ({ params, request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const user = mockMembers.find((u) => u.id === params.id)
    if (!user) {
      return new HttpResponse(null, { status: 404 })
    }
    return HttpResponse.json({
      ...user,
      firstName: (body.firstName as string) ?? user.firstName,
      lastName: (body.lastName as string) ?? user.lastName,
    })
  }),

  // Register user
  http.post('/api/auth/register', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const tenantName = body.tenantName as string
    return HttpResponse.json({
      userId: 'new-user-id',
      email: body.email,
      tenantId: 'new-tenant-id',
      tenantName: tenantName,
      tenantAlias: tenantName.toLowerCase().replace(/\s+/g, '-'),
      message: 'Registration successful',
    }, { status: 201 })
  }),

  // Create tenant
  http.post('/api/tenants', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const name = body.name as string
    return HttpResponse.json({
      id: 'new-tenant-id',
      keycloakOrgId: 'kc-org-new',
      name: name,
      alias: name.toLowerCase().replace(/\s+/g, '-'),
      domains: (body.domains as string[]) || [],
    }, { status: 201 })
  }),
]
