import { http, HttpResponse } from 'msw'
import type {
  User,
  Tenant,
  InvitationResponse,
  Service,
  ParserProfile,
  ParserProfileHistory,
  IngestionKey,
  ParserTemplate,
} from '@/types'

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
  hotRetentionDays: 7,
  coldRetentionDays: 90,
}

export const mockTenants: Tenant[] = [
  {
    id: 'tenant-1',
    keycloakOrgId: 'org-123',
    name: 'Tenant One',
    alias: 'tenant-one',
    domains: ['tenant-one.example.com'],
    hotRetentionDays: 7,
    coldRetentionDays: 90,
  },
  {
    id: 'tenant-2',
    keycloakOrgId: 'org-456',
    name: 'Tenant Two',
    alias: 'tenant-two',
    domains: ['tenant-two.example.com'],
    hotRetentionDays: 7,
    coldRetentionDays: 90,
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

// Mock service data
export const mockServices: Service[] = [
  {
    id: 'svc-1',
    name: 'nginx-proxy',
    description: 'Nginx reverse proxy access logs',
    tenantId: 'tenant-1',
    parserProfileId: 'pp-1',
    ingestionKeyCount: 2,
    createdAt: '2026-01-10T10:00:00Z',
    updatedAt: '2026-02-20T10:00:00Z',
  },
  {
    id: 'svc-2',
    name: 'payment-api',
    description: 'Payment processing service',
    tenantId: 'tenant-1',
    parserProfileId: null,
    ingestionKeyCount: 0,
    createdAt: '2026-02-01T10:00:00Z',
    updatedAt: '2026-02-01T10:00:00Z',
  },
]

export const mockParserProfile: ParserProfile = {
  id: 'pp-1',
  serviceId: 'svc-1',
  name: 'nginx-proxy parser',
  format: 'GROK',
  parsingRules: JSON.stringify({
    type: 'GROK',
    pattern: '%{COMBINEDAPACHELOG}',
    customPatterns: {},
    templateId: 'nginx-access',
    fieldMappings: [
      { sourceField: 'clientip', action: 'KEEP', rename: 'client_ip' },
      { sourceField: 'verb', action: 'KEEP', rename: 'method' },
      { sourceField: 'request', action: 'KEEP', rename: null },
      { sourceField: 'response', action: 'KEEP', rename: 'status' },
      { sourceField: 'bytes', action: 'KEEP', rename: null },
    ],
  }),
  redactionRules: JSON.stringify({
    rules: [
      {
        id: 'built-in-ipv4',
        type: 'BUILT_IN',
        builtInType: 'IPV4',
        replacement: '[REDACTED_IP]',
        scope: 'GLOBAL',
        scopeFields: [],
        enabled: true,
      },
    ],
  }),
  sampleLogs: JSON.stringify({
    lines: [
      '172.16.0.1 - - [15/Jan/2026:10:30:00 +0000] "GET /api/users HTTP/1.1" 200 1234 "https://example.com" "Mozilla/5.0"',
      '10.0.0.5 - admin [15/Jan/2026:10:31:00 +0000] "POST /api/login HTTP/1.1" 302 0 "-" "curl/7.68.0"',
    ],
    multiline: false,
    multilinePattern: null,
  }),
  timestampField: 'timestamp',
  timestampFormat: 'dd/MMM/yyyy:HH:mm:ss Z',
  timestampSource: 'FIELD',
  version: 3,
  extractedFields: ['client_ip', 'method', 'request', 'status', 'bytes'],
  createdAt: '2026-01-10T10:00:00Z',
  updatedAt: '2026-02-20T10:00:00Z',
}

export const mockParserHistory: ParserProfileHistory[] = [
  {
    id: 'pph-3',
    parserProfileId: 'pp-1',
    name: 'nginx-proxy parser',
    format: 'GROK',
    parsingRules: mockParserProfile.parsingRules,
    redactionRules: mockParserProfile.redactionRules,
    sampleLogs: mockParserProfile.sampleLogs,
    timestampField: 'timestamp',
    timestampFormat: 'dd/MMM/yyyy:HH:mm:ss Z',
    timestampSource: 'FIELD',
    version: 3,
    extractedFields: ['client_ip', 'method', 'request', 'status', 'bytes'],
    changedBy: 'test@example.com',
    createdAt: '2026-02-20T10:00:00Z',
  },
  {
    id: 'pph-2',
    parserProfileId: 'pp-1',
    name: 'nginx-proxy parser',
    format: 'GROK',
    parsingRules: JSON.stringify({
      type: 'GROK',
      pattern: '%{COMMONAPACHELOG}',
      customPatterns: {},
      templateId: null,
      fieldMappings: [],
    }),
    redactionRules: null,
    sampleLogs: null,
    timestampField: 'timestamp',
    timestampFormat: 'dd/MMM/yyyy:HH:mm:ss Z',
    timestampSource: 'FIELD',
    version: 2,
    extractedFields: [],
    changedBy: 'test@example.com',
    createdAt: '2026-01-20T10:00:00Z',
  },
  {
    id: 'pph-1',
    parserProfileId: 'pp-1',
    name: 'nginx-proxy parser',
    format: 'GROK',
    parsingRules: JSON.stringify({
      type: 'GROK',
      pattern: '%{COMMONAPACHELOG}',
      customPatterns: {},
      templateId: null,
      fieldMappings: [],
    }),
    redactionRules: null,
    sampleLogs: null,
    timestampField: null,
    timestampFormat: null,
    timestampSource: 'INGEST_TIME',
    version: 1,
    extractedFields: [],
    changedBy: 'test@example.com',
    createdAt: '2026-01-10T10:00:00Z',
  },
]

export const mockIngestionKeys: IngestionKey[] = [
  {
    id: 'ik-1',
    serviceId: 'svc-1',
    name: 'production',
    key: 'lsk_a1b2c3d4e5f6789012345678901234567890123456789012345678901234abcd',
    keyPrefix: 'lsk_a1b2',
    createdAt: '2026-01-10T10:00:00Z',
  },
  {
    id: 'ik-2',
    serviceId: 'svc-1',
    name: 'staging',
    key: 'lsk_z9y8x7w6v5u4321098765432109876543210987654321098765432109876fedc',
    keyPrefix: 'lsk_z9y8',
    createdAt: '2026-02-01T10:00:00Z'
  },
]

const mockRetrievalJobs = [
  {
    jobId: '7d95fe97-3f09-47ef-9cb4-fb5c9f23f58d',
    serviceId: 'svc-1',
    serviceName: 'nginx-proxy',
    status: 'COMPLETED',
    progress: { recordsScanned: 1000, recordsMatched: 900, recordsIndexed: 900 },
    restoreIndex: 'logs-restore-v1-tenant-1--svc-1-7d95fe97',
    from: '2026-03-10T00:00:00Z',
    to: '2026-03-10T06:00:00Z',
    ttlHours: 24,
    createdAt: '2026-03-10T07:00:00Z',
    expiresAt: '2026-03-11T07:00:00Z',
    truncated: false,
    errorMessage: null,
  },
]

const mockDashboardVolume = {
  services: [
    {
      serviceId: 'svc-1',
      buckets: [
        { timestamp: '2026-04-17T10:00:00Z', count: 12 },
        { timestamp: '2026-04-17T11:00:00Z', count: 9 },
      ],
    },
    {
      serviceId: 'svc-2',
      buckets: [
        { timestamp: '2026-04-17T10:00:00Z', count: 4 },
        { timestamp: '2026-04-17T11:00:00Z', count: 7 },
      ],
    },
  ],
}

const mockDashboardServicesSummary = {
  services: [
    {
      serviceId: 'svc-1',
      totalLogs24h: 1240,
      lastLogTimestamp: '2026-04-17T11:05:00Z',
    },
    {
      serviceId: 'svc-2',
      totalLogs24h: 983,
      lastLogTimestamp: '2026-04-17T10:58:00Z',
    },
  ],
}

const mockRecentAlertFires = [
  {
    id: 'fire-1',
    alertRuleId: 'rule-1',
    alertRuleName: 'High error rate',
    serviceId: 'svc-1',
    serviceName: 'nginx-proxy',
    firedAt: '2026-04-17T10:45:00Z',
    evaluatedCount: 120,
    notificationStatus: 'SUCCESS',
  },
]

export const mockTemplates: ParserTemplate[] = [
  {
    id: 'nginx-access',
    name: 'Nginx Access Log',
    category: 'WEB_SERVER',
    parserType: 'GROK',
    pattern: '%{COMBINEDAPACHELOG}',
    sampleLogs: [
      '172.16.0.1 - - [15/Jan/2026:10:30:00 +0000] "GET /api/users HTTP/1.1" 200 1234 "https://example.com" "Mozilla/5.0"',
    ],
    expectedFields: {
      clientip: { type: 'ip', description: 'Client IP address', sample: '172.16.0.1' },
      ident: { type: 'keyword', description: 'Identity', sample: '-' },
      auth: { type: 'keyword', description: 'Auth user', sample: '-' },
      timestamp: { type: 'date', description: 'Request timestamp', sample: '15/Jan/2026:10:30:00 +0000' },
      verb: { type: 'keyword', description: 'HTTP method', sample: 'GET' },
      request: { type: 'text', description: 'Request path', sample: '/api/users' },
      httpversion: { type: 'keyword', description: 'HTTP version', sample: '1.1' },
      response: { type: 'integer', description: 'Response status code', sample: '200' },
      bytes: { type: 'long', description: 'Response size in bytes', sample: '1234' },
      referrer: { type: 'text', description: 'Referrer URL', sample: 'https://example.com' },
      agent: { type: 'text', description: 'User agent string', sample: 'Mozilla/5.0' },
    },
    suggestedTimestampField: 'timestamp',
    suggestedTimestampFormat: 'dd/MMM/yyyy:HH:mm:ss Z',
  },
  {
    id: 'apache-combined',
    name: 'Apache Combined Access Log',
    category: 'WEB_SERVER',
    parserType: 'GROK',
    pattern: '%{COMBINEDAPACHELOG}',
    sampleLogs: [
      '192.168.1.1 - frank [10/Oct/2026:13:55:36 -0700] "GET /apache_pb.gif HTTP/1.0" 200 2326 "http://www.example.com/start.html" "Mozilla/4.08"',
    ],
    expectedFields: {
      clientip: { type: 'ip', description: 'Client IP address', sample: '192.168.1.1' },
      verb: { type: 'keyword', description: 'HTTP method', sample: 'GET' },
      request: { type: 'text', description: 'Request path', sample: '/apache_pb.gif' },
      response: { type: 'integer', description: 'Status code', sample: '200' },
      bytes: { type: 'long', description: 'Response bytes', sample: '2326' },
    },
    suggestedTimestampField: 'timestamp',
    suggestedTimestampFormat: 'dd/MMM/yyyy:HH:mm:ss Z',
  },
  {
    id: 'syslog-rfc3164',
    name: 'Syslog RFC 3164',
    category: 'SYSTEM',
    parserType: 'GROK',
    pattern: '%{SYSLOGLINE}',
    sampleLogs: ['Jan 15 10:30:00 myhost sshd[12345]: Accepted publickey for user from 10.0.0.1 port 22 ssh2'],
    expectedFields: {
      timestamp: { type: 'date', description: 'Syslog timestamp', sample: 'Jan 15 10:30:00' },
      logsource: { type: 'keyword', description: 'Log source host', sample: 'myhost' },
      program: { type: 'keyword', description: 'Program name', sample: 'sshd' },
      pid: { type: 'integer', description: 'Process ID', sample: '12345' },
      message: { type: 'text', description: 'Log message', sample: 'Accepted publickey for user from 10.0.0.1 port 22 ssh2' },
    },
    suggestedTimestampField: 'timestamp',
    suggestedTimestampFormat: 'MMM dd HH:mm:ss',
  },
  {
    id: 'json-structured',
    name: 'JSON Structured Logging',
    category: 'APPLICATION',
    parserType: 'JSON',
    pattern: '',
    sampleLogs: ['{"timestamp":"2026-01-15T10:30:00Z","level":"INFO","message":"Request processed","service":"api"}'],
    expectedFields: {
      timestamp: { type: 'date', description: 'Event timestamp', sample: '2026-01-15T10:30:00Z' },
      level: { type: 'keyword', description: 'Log level', sample: 'INFO' },
      message: { type: 'text', description: 'Log message', sample: 'Request processed' },
    },
    suggestedTimestampField: 'timestamp',
    suggestedTimestampFormat: 'ISO8601',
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
      hotRetentionDays: (body.hotRetentionDays as number) ?? tenant.hotRetentionDays,
      coldRetentionDays: (body.coldRetentionDays as number) ?? tenant.coldRetentionDays,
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

  // Get member roles
  http.get('/api/tenants/:tenantId/members/:userId/roles', () => {
    return HttpResponse.json({
      userId: 'user-123',
      roles: [{ id: 'role-1', name: 'ADMIN', description: 'Administrator', isSystem: true, isImmutable: true, permissions: [], createdAt: '2026-01-01T00:00:00Z', updatedAt: '2026-01-01T00:00:00Z' }],
      effectivePermissions: [],
    })
  }),

  // Assign role
  http.post('/api/tenants/:tenantId/members/:userId/roles', () => {
    return new HttpResponse(null, { status: 201 })
  }),

  // Remove role
  http.delete('/api/tenants/:tenantId/members/:userId/roles/:roleId', () => {
    return new HttpResponse(null, { status: 204 })
  }),

  // Get all permissions
  http.get('/api/roles/permissions', () => {
    return HttpResponse.json([])
  }),

  // Get tenant roles
  http.get('/api/roles', () => {
    return HttpResponse.json([])
  }),

  // Get role by ID
  http.get('/api/roles/:id', () => {
    return HttpResponse.json({
      id: 'role-1', name: 'ADMIN', description: 'Administrator',
      isSystem: true, isImmutable: true, permissions: [],
      createdAt: '2026-01-01T00:00:00Z', updatedAt: '2026-01-01T00:00:00Z',
    })
  }),

  // Get user permissions
  http.get('/api/users/me/permissions', () => {
    return HttpResponse.json({
      userId: 'user-123',
      roles: [],
      effectivePermissions: [],
    })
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
      hotRetentionDays: 7,
      coldRetentionDays: 90,
    }, { status: 201 })
  }),

  // Services
  http.get('/api/services', () => {
    return HttpResponse.json(mockServices)
  }),

  // Dashboard aggregations
  http.get('/api/search/aggregations/dashboard/volume', () => {
    return HttpResponse.json(mockDashboardVolume)
  }),

  http.get('/api/search/aggregations/dashboard/services-summary', () => {
    return HttpResponse.json(mockDashboardServicesSummary)
  }),

  // Recent alert fires
  http.get('/api/alert-rules/fires/recent', () => {
    return HttpResponse.json(mockRecentAlertFires)
  }),

  http.get('/api/selective-retrieval/jobs', () => {
    return HttpResponse.json({
      items: mockRetrievalJobs,
      page: 0,
      size: 20,
      total: mockRetrievalJobs.length,
    })
  }),

  http.get('/api/selective-retrieval/jobs/:jobId', ({ params }) => {
    const match = mockRetrievalJobs.find((j) => j.jobId === params.jobId)
    if (match) return HttpResponse.json(match)
    return new HttpResponse(null, { status: 404 })
  }),

  http.post('/api/selective-retrieval/jobs', async ({ request }) => {
    const body = (await request.json()) as {
      serviceId: string
      from: string
      to: string
      ttlHours: number
      maxRecords?: number
    }
    const service = mockServices.find((s) => s.id === body.serviceId)
    const created = {
      jobId: `job-${Date.now()}`,
      serviceId: body.serviceId,
      serviceName: service?.name ?? body.serviceId,
      status: 'QUEUED',
      progress: { recordsScanned: 0, recordsMatched: 0, recordsIndexed: 0 },
      restoreIndex: '',
      from: body.from,
      to: body.to,
      ttlHours: body.ttlHours,
      createdAt: new Date().toISOString(),
      expiresAt: new Date(Date.now() + body.ttlHours * 60 * 60 * 1000).toISOString(),
      truncated: false,
      errorMessage: null,
    }
    mockRetrievalJobs.unshift(created)
    return HttpResponse.json(created, { status: 201 })
  }),

  http.get('/api/services/:id', ({ params }) => {
    const svc = mockServices.find((s) => s.id === params.id)
    if (svc) return HttpResponse.json(svc)
    return new HttpResponse(null, { status: 404 })
  }),

  http.post('/api/services', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const newService: Service = {
      id: `svc-${Date.now()}`,
      name: body.name as string,
      description: (body.description as string) ?? '',
      tenantId: 'tenant-1',
      parserProfileId: null,
      ingestionKeyCount: 0,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    }
    return HttpResponse.json(newService, { status: 201 })
  }),

  http.put('/api/services/:id', async ({ params, request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const svc = mockServices.find((s) => s.id === params.id)
    if (!svc) return new HttpResponse(null, { status: 404 })
    return HttpResponse.json({ ...svc, ...body })
  }),

  http.delete('/api/services/:id', () => {
    return new HttpResponse(null, { status: 204 })
  }),

  // Parser Profiles
  http.post('/api/parser-profiles/preview', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const lines = body.sampleLines as string[]
    const results = lines.map((line, i) => {
      try {
        if (body.format === 'JSON') {
          const parsed = JSON.parse(line)
          const redacted = body.redactionRules
            ? Object.fromEntries(
              Object.entries(parsed).map(([k, v]) => {
                if (typeof v === 'string' && /\b\d{1,3}\.\d{1,3}\.\d{1,3}\.\d{1,3}\b/.test(v)) {
                  return [k, v.replace(/\b\d{1,3}\.\d{1,3}\.\d{1,3}\.\d{1,3}\b/g, '[REDACTED_IP]')]
                }
                return [k, v]
              })
            )
            : null
          return {
            lineNumber: i + 1,
            raw: line,
            parsed,
            redacted,
            timestamp: parsed.timestamp ?? null,
            timestampValid: !!parsed.timestamp,
            error: null,
          }
        }
        const parsed = {
          clientip: '172.16.0.1',
          verb: 'GET',
          request: '/api/users',
          response: '200',
          bytes: '1234',
          timestamp: '15/Jan/2026:10:30:00 +0000',
        }
        return {
          lineNumber: i + 1,
          raw: line,
          parsed,
          redacted: body.redactionRules ? {
            ...parsed,
            clientip: '[REDACTED_IP]',
          } : null,
          timestamp: '15/Jan/2026:10:30:00 +0000',
          timestampValid: true,
          error: null,
        }
      } catch {
        return {
          lineNumber: i + 1,
          raw: line,
          parsed: null,
          redacted: null,
          timestamp: null,
          timestampValid: false,
          error: 'Failed to parse line',
        }
      }
    })

    const successCount = results.filter((r) => r.error === null).length
    return HttpResponse.json({
      results,
      errors: results.filter((r) => r.error).map((r) => r.error as string),
      successCount,
      failureCount: results.length - successCount,
    })
  }),

  http.post('/api/parser-profiles/detect', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const lines = body.sampleLines as string[]
    const firstLine = lines[0] ?? ''

    const isJson = firstLine.trimStart().startsWith('{')
    return HttpResponse.json({
      detectedFormat: isJson ? 'JSON' : 'GROK',
      confidence: isJson ? 0.95 : 0.85,
      suggestedTemplateId: isJson ? null : 'nginx-access',
      suggestedTemplateName: isJson ? null : 'Nginx Access Log',
      fieldTree: isJson
        ? { timestamp: { type: 'date', sample: '2026-01-15T10:30:00Z' }, level: { type: 'keyword', sample: 'INFO' }, message: { type: 'text', sample: 'Request processed' } }
        : { clientip: { type: 'ip', sample: '172.16.0.1' }, verb: { type: 'keyword', sample: 'GET' }, response: { type: 'integer', sample: '200' } },
      suggestedPattern: isJson ? null : '%{COMBINEDAPACHELOG}',
      suggestedTimestampField: 'timestamp',
      suggestedTimestampFormat: isJson ? 'ISO8601' : 'dd/MMM/yyyy:HH:mm:ss Z',
    })
  }),

  http.get('/api/parser-profiles/templates', () => {
    return HttpResponse.json(mockTemplates)
  }),

  http.get('/api/parser-profiles/templates/:id', ({ params }) => {
    const template = mockTemplates.find((t) => t.id === params.id)
    if (template) return HttpResponse.json(template)
    return new HttpResponse(null, { status: 404 })
  }),

  // Parameterized parser profile routes (AFTER specific paths)
  http.get('/api/parser-profiles', () => {
    return HttpResponse.json([mockParserProfile])
  }),

  http.get('/api/parser-profiles/:id', ({ params }) => {
    if (params.id === mockParserProfile.id) return HttpResponse.json(mockParserProfile)
    return new HttpResponse(null, { status: 404 })
  }),

  http.post('/api/parser-profiles', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const profile: ParserProfile = {
      id: `pp-${Date.now()}`,
      serviceId: body.serviceId as string,
      name: body.name as string,
      format: body.format as ParserProfile['format'],
      parsingRules: body.parsingRules as string,
      redactionRules: (body.redactionRules as string) ?? null,
      sampleLogs: (body.sampleLogs as string) ?? null,
      timestampField: (body.timestampField as string) ?? null,
      timestampFormat: (body.timestampFormat as string) ?? null,
      timestampSource: (body.timestampSource as ParserProfile['timestampSource']) ?? 'INGEST_TIME',
      version: 1,
      extractedFields: (body.extractedFields as string[]) ?? [],
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    }
    return HttpResponse.json(profile, { status: 201 })
  }),

  http.put('/api/parser-profiles/:id', async ({ params, request }) => {
    const body = (await request.json()) as Record<string, unknown>
    if (params.id !== mockParserProfile.id) return new HttpResponse(null, { status: 404 })
    return HttpResponse.json({
      ...mockParserProfile,
      ...body,
      version: mockParserProfile.version + 1,
      updatedAt: new Date().toISOString(),
    })
  }),

  http.delete('/api/parser-profiles/:id', () => {
    return new HttpResponse(null, { status: 204 })
  }),

  http.get('/api/parser-profiles/:id/history', ({ params }) => {
    if (params.id === mockParserProfile.id) return HttpResponse.json(mockParserHistory)
    return HttpResponse.json([])
  }),

  http.post('/api/parser-profiles/:id/rollback/:version', ({ params }) => {
    return HttpResponse.json({
      ...mockParserProfile,
      version: mockParserProfile.version + 1,
      parsingRules: mockParserHistory.find(
        (h) => h.version === Number(params.version)
      )?.parsingRules ?? mockParserProfile.parsingRules,
    })
  }),

  // Ingestion Keys
  http.get('/api/ingestion-keys/service/:serviceId', ({ params }) => {
    return HttpResponse.json(mockIngestionKeys.filter((k) => k.serviceId === params.serviceId))
  }),

  http.post('/api/ingestion-keys', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const key: IngestionKey = {
      id: `ik-${Date.now()}`,
      serviceId: body.serviceId as string,
      name: body.name as string,
      key: `lsk_${Math.random().toString(36).slice(2)}${Math.random().toString(36).slice(2)}`.slice(0, 68),
      keyPrefix: 'lsk_rand',
      createdAt: new Date().toISOString(),
    }
    return HttpResponse.json(key, { status: 201 })
  }),

  http.delete('/api/ingestion-keys/:id', () => {
    return new HttpResponse(null, { status: 204 })
  }),
]
