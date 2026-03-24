export type LogFormat = 'JSON' | 'GROK'

export type TimestampSource = 'FIELD' | 'INGEST_TIME'

export interface Service {
  id: string
  name: string
  description: string
  tenantId: string
  parserProfileId: string | null
  ingestionKeyCount: number
  createdAt: string
  updatedAt: string
}

export interface CreateServiceRequest {
  name: string
  description?: string
}

export interface UpdateServiceRequest {
  name?: string
  description?: string
}

export interface FieldMapping {
  sourceField: string
  action: 'KEEP' | 'DROP'
  rename: string | null
}

export interface JsonParsingRules {
  type: 'JSON'
  fields: Array<{
    sourcePath: string
    action: 'KEEP' | 'DROP'
    rename: string | null
  }>
  flattenDepth: number
  dropUnmapped: boolean
}

export interface GrokParsingRules {
  type: 'GROK'
  pattern: string
  customPatterns: Record<string, string>
  templateId: string | null
  fieldMappings: FieldMapping[]
}

export type ParsingRules = JsonParsingRules | GrokParsingRules

export interface RedactionRule {
  id: string
  type: 'BUILT_IN' | 'CUSTOM'
  builtInType?: 'EMAIL' | 'IPV4' | 'IPV6' | 'CREDIT_CARD' | 'SSN'
  pattern?: string
  replacement: string
  scope: 'GLOBAL' | 'FIELD'
  scopeFields: string[]
  enabled: boolean
}

export interface RedactionRules {
  rules: RedactionRule[]
}

export interface SampleLogs {
  lines: string[]
  multiline: boolean
  multilinePattern: string | null
}

export interface ParserProfile {
  id: string
  serviceId: string
  name: string
  description?: string
  format: LogFormat
  parsingRules: string
  redactionRules: string | null
  sampleLogs: string | null
  timestampField: string | null
  timestampFormat: string | null
  timestampSource: TimestampSource
  version: number
  extractedFields: string[]
  createdAt: string
  updatedAt: string
}

export interface ParserProfileHistory {
  id: string
  parserProfileId: string
  name: string
  description?: string
  format: LogFormat
  parsingRules: string
  redactionRules: string | null
  sampleLogs: string | null
  timestampField: string | null
  timestampFormat: string | null
  timestampSource: TimestampSource
  version: number
  extractedFields: string[]
  changedBy: string
  createdAt: string
}

export interface CreateParserProfileRequest {
  serviceId: string
  name: string
  format: LogFormat
  parsingRules: string
  redactionRules?: string
  sampleLogs?: string
  timestampField?: string
  timestampFormat?: string
  timestampSource?: TimestampSource
}

export interface UpdateParserProfileRequest {
  name?: string
  format?: LogFormat
  parsingRules?: string
  redactionRules?: string
  sampleLogs?: string
  timestampField?: string
  timestampFormat?: string
  timestampSource?: TimestampSource
}

export interface ParsedLogPreview {
  lineNumber: number
  raw: string
  parsed: Record<string, unknown> | null
  redacted: Record<string, unknown> | null
  timestamp: string | null
  timestampValid: boolean
  error: string | null
}

export interface PreviewParserProfileRequest {
  format: LogFormat
  parsingRules: string
  redactionRules?: string
  timestampField?: string
  timestampFormat?: string
  timestampSource?: TimestampSource
  sampleLines: string[]
}

export interface PreviewParserProfileResponse {
  results: ParsedLogPreview[]
  errors: string[]
  successCount: number
  failureCount: number
}

export interface DetectFormatRequest {
  sampleLines: string[]
}

export interface DetectionResultResponse {
  detectedFormat: LogFormat
  confidence: number
  suggestedTemplateId: string | null
  suggestedTemplateName: string | null
  fieldTree: Record<string, { type: string; sample: string }>
  suggestedPattern: string | null
  suggestedTimestampField: string | null
  suggestedTimestampFormat: string | null
}

export interface ParserTemplate {
  id: string
  name: string
  category: string
  parserType: LogFormat
  pattern: string
  sampleLogs: string[]
  expectedFields: Record<string, { type: string; description?: string; sample?: string }>
  suggestedTimestampField: string | null
  suggestedTimestampFormat: string | null
  detectionPatterns?: string[]
}

export interface IngestionKey {
  id: string
  serviceId: string
  name: string
  key: string | null
  keyPrefix?: string
  createdAt: string
}

export interface CreateIngestionKeyRequest {
  serviceId: string
  name: string
}
