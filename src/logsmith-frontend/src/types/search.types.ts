export interface LogSearchRequest {
  serviceId: string
  query?: string
  from?: string
  to?: string
  level?: string
  fieldFilters?: Record<string, string>
  searchAfter?: unknown[]
  size?: number
  sortField?: string
  sortOrder?: 'asc' | 'desc'
}

export interface AggregationRequest {
  serviceId: string
  query?: string
  from?: string
  to?: string
  level?: string
  fieldFilters?: Record<string, string>
}

export interface LogSearchResponse {
  hits: LogEntry[]
  totalHits: number
  hasMore: boolean
  searchAfter: unknown[]
  tookMs: number
}

export interface LogEntry {
  id: string
  timestamp: string | null
  level: string | null
  message: string | null
  raw: string | null
  fields: Record<string, unknown>
}

export interface LevelHistogramBucket {
  timestamp: string
  level: string
  count: number
}

export interface LevelHistogramResponse {
  buckets: LevelHistogramBucket[]
  totalCount: number
}

export interface LevelDistributionResponse {
  levels: Record<string, number>
  totalCount: number
}

export interface TopValuesResponse {
  field: string
  values: Array<{ value: string; count: number }>
}

export interface FieldInfo {
  name: string
  type: string
  searchable: boolean
}

export type LogLevel = 'ERROR' | 'WARN' | 'INFO' | 'DEBUG' | 'TRACE'

export const LOG_LEVEL_COLORS: Record<string, string> = {
  ERROR: '#f85149',
  WARN: '#d29922',
  INFO: '#3fb950',
  DEBUG: '#58a6ff',
  TRACE: '#bc8cff',
}

export const LOG_LEVEL_ORDER: string[] = ['ERROR', 'WARN', 'INFO', 'DEBUG', 'TRACE']

export interface FieldFilter {
  id: string
  field: string
  value: string
  enabled: boolean
  negated: boolean
}

export type TimeRangePreset =
  | '1m' | '5m' | '15m' | '30m' | '1h' | '3h'
  | '6h' | '12h' | '24h' | '2d' | '7d' | '30d'
  | 'yesterday' | 'day-before' | '3d-ago' | '4d-ago' | '5d-ago' | '6d-ago'
  | 'last-week-day' | 'prev-week' | '2w-ago' | '3w-ago' | '4w-ago'
  | 'prev-month' | '2mo-ago' | '3mo-ago'
  | 'today' | 'today-so-far' | 'this-week' | 'this-week-so-far'
  | 'this-month' | 'this-month-so-far'
  | 'custom'

export interface TimeRange {
  from: string
  to: string
  preset: TimeRangePreset
}

export interface LogSearchParams {
  serviceId: string
  query: string
  timeRange: TimeRange
  activeLevels: string[]
  fieldFilters: FieldFilter[]
  sortOrder: 'asc' | 'desc'
}

export interface ToolbarPreferences {
  wrapLines: boolean
  displayMs: boolean
  timestampField?: '@timestamp' | 'ingested_at'
}

export type SuggestionType = 'field' | 'operator' | 'value'

export interface Suggestion {
  type: SuggestionType
  label: string
  detail?: string
  insertText: string
}

export interface QueryContext {
  type: 'field' | 'operator' | 'value' | 'empty'
  fieldName?: string
  partial: string
  replaceStart: number
  replaceEnd: number
}
