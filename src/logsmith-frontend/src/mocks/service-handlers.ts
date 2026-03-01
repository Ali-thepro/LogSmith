import { http, HttpResponse } from 'msw'
import type {
  Service,
  ParserProfile,
  ParserProfileHistory,
  IngestionKey,
  ParserTemplate,
} from '@/types'

const mockServices: Service[] = [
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

const mockParserProfile: ParserProfile = {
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
      { sourceField: 'clientip', action: 'keep', rename: 'client_ip' },
      { sourceField: 'verb', action: 'keep', rename: 'method' },
      { sourceField: 'request', action: 'keep', rename: null },
      { sourceField: 'response', action: 'keep', rename: 'status' },
      { sourceField: 'bytes', action: 'keep', rename: null },
    ],
  }),
  redactionRules: JSON.stringify({
    rules: [{
      id: 'built-in-ipv4',
      type: 'BUILT_IN',
      builtInType: 'IPV4',
      replacement: '[REDACTED_IP]',
      scope: 'GLOBAL',
      scopeFields: [],
      enabled: true,
    }],
  }),
  formatDetails: null,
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
  version: 3,
  createdBy: 'test@example.com',
  updatedBy: 'test@example.com',
  createdAt: '2026-01-10T10:00:00Z',
  updatedAt: '2026-02-20T10:00:00Z',
}

const mockHistory: ParserProfileHistory[] = [
  {
    id: 'pph-3', parserProfileId: 'pp-1', name: 'nginx-proxy parser', format: 'GROK',
    parsingRules: mockParserProfile.parsingRules, redactionRules: mockParserProfile.redactionRules,
    formatDetails: null, sampleLogs: mockParserProfile.sampleLogs,
    timestampField: 'timestamp', timestampFormat: 'dd/MMM/yyyy:HH:mm:ss Z',
    version: 3, changedBy: 'test@example.com', changedAt: '2026-02-20T10:00:00Z',
  },
  {
    id: 'pph-2', parserProfileId: 'pp-1', name: 'nginx-proxy parser', format: 'GROK',
    parsingRules: JSON.stringify({ type: 'GROK', pattern: '%{COMMONAPACHELOG}', customPatterns: {}, templateId: null, fieldMappings: [] }),
    redactionRules: null, formatDetails: null, sampleLogs: null,
    timestampField: 'timestamp', timestampFormat: 'dd/MMM/yyyy:HH:mm:ss Z',
    version: 2, changedBy: 'test@example.com', changedAt: '2026-01-20T10:00:00Z',
  },
  {
    id: 'pph-1', parserProfileId: 'pp-1', name: 'nginx-proxy parser', format: 'REGEX',
    parsingRules: JSON.stringify({ type: 'REGEX', pattern: '^(?<ip>\\S+) .+$', flags: [], fieldMappings: [] }),
    redactionRules: null, formatDetails: null, sampleLogs: null,
    timestampField: null, timestampFormat: null,
    version: 1, changedBy: 'test@example.com', changedAt: '2026-01-10T10:00:00Z',
  },
]

const mockIngestionKeys: IngestionKey[] = [
  {
    id: 'ik-1', serviceId: 'svc-1', name: 'production',
    key: 'ik_live_a1b2c3d4e5f6789012345678',
    createdAt: '2026-01-10T10:00:00Z', lastUsedAt: '2026-02-27T08:00:00Z',
  },
  {
    id: 'ik-2', serviceId: 'svc-1', name: 'staging',
    key: 'ik_test_z9y8x7w6v5u4321098765432',
    createdAt: '2026-02-01T10:00:00Z', lastUsedAt: null,
  },
]

const mockTemplates: ParserTemplate[] = [
  {
    id: 'nginx-access', name: 'Nginx Access Log', category: 'WEB_SERVER', parserType: 'GROK',
    pattern: '%{COMBINEDAPACHELOG}', customPatterns: {},
    sampleLogs: ['172.16.0.1 - - [15/Jan/2026:10:30:00 +0000] "GET /api/users HTTP/1.1" 200 1234 "https://example.com" "Mozilla/5.0"'],
    expectedFields: {
      clientip: { type: 'ip', description: 'Client IP address' },
      timestamp: { type: 'date', description: 'Request timestamp' },
      verb: { type: 'keyword', description: 'HTTP method' },
      request: { type: 'text', description: 'Request path' },
      response: { type: 'integer', description: 'Response status code' },
      bytes: { type: 'long', description: 'Response size in bytes' },
    },
    suggestedTimestampField: 'timestamp', suggestedTimestampFormat: 'dd/MMM/yyyy:HH:mm:ss Z',
    detectionPatterns: ['^\\S+ \\S+ \\S+ \\[.+\\] "\\w+ .+ HTTP/'], suggestedRedactions: [],
  },
  {
    id: 'syslog-rfc3164', name: 'Syslog RFC 3164', category: 'SYSTEM', parserType: 'GROK',
    pattern: '%{SYSLOGLINE}', customPatterns: {},
    sampleLogs: ['Jan 15 10:30:00 myhost sshd[12345]: Accepted publickey for user from 10.0.0.1 port 22 ssh2'],
    expectedFields: { timestamp: { type: 'date', description: 'Syslog timestamp' }, program: { type: 'keyword', description: 'Program name' }, message: { type: 'text', description: 'Log message' } },
    suggestedTimestampField: 'timestamp', suggestedTimestampFormat: 'MMM dd HH:mm:ss',
    detectionPatterns: ['^\\w{3}\\s+\\d{1,2} \\d{2}:\\d{2}:\\d{2}'], suggestedRedactions: [],
  },
  {
    id: 'json-structured', name: 'JSON Structured Logging', category: 'APPLICATION', parserType: 'JSON',
    pattern: '', customPatterns: {},
    sampleLogs: ['{"timestamp":"2026-01-15T10:30:00Z","level":"INFO","message":"Request processed"}'],
    expectedFields: { timestamp: { type: 'date', description: 'Event timestamp' }, level: { type: 'keyword', description: 'Log level' }, message: { type: 'text', description: 'Log message' } },
    suggestedTimestampField: 'timestamp', suggestedTimestampFormat: 'ISO8601',
    detectionPatterns: ['^\\s*\\{'], suggestedRedactions: [],
  },
]

export const serviceHandlers = [
  // --- Services ---
  http.get('/api/services', () => HttpResponse.json(mockServices)),

  http.post('/api/services', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const svc: Service = {
      id: `svc-${Date.now()}`, name: body.name as string,
      description: (body.description as string) ?? '', tenantId: 'tenant-1',
      parserProfileId: null, ingestionKeyCount: 0,
      createdAt: new Date().toISOString(), updatedAt: new Date().toISOString(),
    }
    mockServices.push(svc)
    return HttpResponse.json(svc, { status: 201 })
  }),

  http.get('/api/services/:id', ({ params }) => {
    const svc = mockServices.find((s) => s.id === params.id)
    return svc ? HttpResponse.json(svc) : new HttpResponse(null, { status: 404 })
  }),

  http.put('/api/services/:id', async ({ params, request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const svc = mockServices.find((s) => s.id === params.id)
    if (!svc) return new HttpResponse(null, { status: 404 })
    return HttpResponse.json({ ...svc, ...body })
  }),

  http.delete('/api/services/:id', () => new HttpResponse(null, { status: 204 })),

  // --- Parser Profiles: specific paths MUST come before parameterized :id routes ---
  http.get('/api/parser-profiles/templates', () => HttpResponse.json(mockTemplates)),

  http.get('/api/parser-profiles/templates/:id', ({ params }) => {
    const t = mockTemplates.find((tmpl) => tmpl.id === params.id)
    return t ? HttpResponse.json(t) : new HttpResponse(null, { status: 404 })
  }),

  http.post('/api/parser-profiles/preview', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const lines = body.sampleLines as string[]
    const results = lines.map((line, i) => {
      try {
        if (body.format === 'JSON') {
          const parsed = JSON.parse(line)
          return {
            lineNumber: i + 1, raw: line, parsed,
            redacted: body.redactionRules ? parsed : null,
            timestamp: parsed.timestamp ?? null, timestampValid: !!parsed.timestamp, error: null,
          }
        }
        return {
          lineNumber: i + 1, raw: line,
          parsed: { clientip: '172.16.0.1', verb: 'GET', request: '/api/users', response: '200', bytes: '1234', timestamp: '15/Jan/2026:10:30:00 +0000' },
          redacted: body.redactionRules ? { clientip: '[REDACTED_IP]', verb: 'GET', request: '/api/users', response: '200', bytes: '1234', timestamp: '15/Jan/2026:10:30:00 +0000' } : null,
          timestamp: '15/Jan/2026:10:30:00 +0000', timestampValid: true, error: null,
        }
      } catch {
        return { lineNumber: i + 1, raw: line, parsed: null, redacted: null, timestamp: null, timestampValid: false, error: 'Failed to parse line' }
      }
    })
    const successCount = results.filter((r) => !r.error).length
    return HttpResponse.json({ results, errors: results.filter((r) => r.error).map((r) => r.error), successCount, failureCount: results.length - successCount })
  }),

  http.post('/api/parser-profiles/detect', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const lines = body.sampleLines as string[]
    const isJson = (lines[0] ?? '').trimStart().startsWith('{')
    return HttpResponse.json({
      detectedFormat: isJson ? 'JSON' : 'GROK',
      confidence: isJson ? 0.95 : 0.85,
      suggestedTemplateId: isJson ? null : 'nginx-access',
      suggestedTemplateName: isJson ? null : 'Nginx Access Log',
      fieldTree: isJson
        ? { timestamp: { type: 'date', sample: '2026-01-15T10:30:00Z' }, level: { type: 'keyword', sample: 'INFO' } }
        : { clientip: { type: 'ip', sample: '172.16.0.1' }, verb: { type: 'keyword', sample: 'GET' } },
      suggestedPattern: isJson ? null : '%{COMBINEDAPACHELOG}',
      suggestedTimestampField: 'timestamp',
      suggestedTimestampFormat: isJson ? 'ISO8601' : 'dd/MMM/yyyy:HH:mm:ss Z',
      suggestedRedactions: [],
    })
  }),

  http.post('/api/parser-profiles', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const profile: ParserProfile = {
      id: `pp-${Date.now()}`, serviceId: body.serviceId as string,
      name: body.name as string, format: body.format as ParserProfile['format'],
      parsingRules: body.parsingRules as string,
      redactionRules: (body.redactionRules as string) ?? null,
      formatDetails: null, sampleLogs: (body.sampleLogs as string) ?? null,
      timestampField: (body.timestampField as string) ?? null,
      timestampFormat: (body.timestampFormat as string) ?? null,
      version: 1, createdBy: 'test@example.com', updatedBy: 'test@example.com',
      createdAt: new Date().toISOString(), updatedAt: new Date().toISOString(),
    }
    return HttpResponse.json(profile, { status: 201 })
  }),

  // Parameterized :id routes come after all specific paths
  http.get('/api/parser-profiles/:id', ({ params }) => {
    if (params.id === mockParserProfile.id) return HttpResponse.json(mockParserProfile)
    return new HttpResponse(null, { status: 404 })
  }),

  http.put('/api/parser-profiles/:id', async ({ params, request }) => {
    const body = (await request.json()) as Record<string, unknown>
    if (params.id !== mockParserProfile.id) return new HttpResponse(null, { status: 404 })
    return HttpResponse.json({
      ...mockParserProfile, ...body,
      version: mockParserProfile.version + 1, updatedAt: new Date().toISOString(),
    })
  }),

  http.delete('/api/parser-profiles/:id', () => new HttpResponse(null, { status: 204 })),

  http.get('/api/parser-profiles/:id/history', ({ params }) => {
    if (params.id === mockParserProfile.id) return HttpResponse.json(mockHistory)
    return HttpResponse.json([])
  }),

  http.post('/api/parser-profiles/:id/rollback/:version', ({ params }) => {
    const histEntry = mockHistory.find((h) => h.version === Number(params.version))
    return HttpResponse.json({
      ...mockParserProfile, version: mockParserProfile.version + 1,
      parsingRules: histEntry?.parsingRules ?? mockParserProfile.parsingRules,
    })
  }),

  // --- Ingestion Keys ---
  http.get('/api/ingestion-keys', ({ request }) => {
    const url = new URL(request.url)
    const serviceId = url.searchParams.get('serviceId')
    const keys = serviceId ? mockIngestionKeys.filter((k) => k.serviceId === serviceId) : mockIngestionKeys
    return HttpResponse.json(keys)
  }),

  http.post('/api/ingestion-keys', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>
    const key: IngestionKey = {
      id: `ik-${Date.now()}`, serviceId: body.serviceId as string, name: body.name as string,
      key: `ik_live_${Math.random().toString(36).slice(2, 26)}`,
      createdAt: new Date().toISOString(), lastUsedAt: null,
    }
    return HttpResponse.json(key, { status: 201 })
  }),

  http.delete('/api/ingestion-keys/:id', () => new HttpResponse(null, { status: 204 })),
]
