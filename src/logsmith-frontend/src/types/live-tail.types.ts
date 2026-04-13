import type { LogEntry, FieldFilter } from './search.types'

export interface LiveTailFieldFilter {
  field: string
  value: string
  negate: boolean
}

export interface LiveTailRequest {
  serviceId: string
  query?: string
  levels?: string[]
  fieldFilters?: LiveTailFieldFilter[]
}

export interface LiveTailQueryUpdate {
  query?: string
  levels?: string[]
  fieldFilters?: LiveTailFieldFilter[]
}

export interface ErrorPayload {
  reason: string
  message?: string
}

export interface ReadyPayload {
  streamId: string
}

export type LiveTailEvent =
  | { type: 'ready'; data: ReadyPayload }
  | { type: 'log'; data: LogEntry }
  | { type: 'error'; data: ErrorPayload }
  | { type: 'auth-expiring'; data: { reason: string } }
  | { type: 'idle-timeout'; data: Record<string, never> }

export type LiveStatus =
  | 'idle'
  | 'connecting'
  | 'streaming'
  | 'paused'
  | 'error'
  | 'timed-out'

export interface LiveTailFreezeState {
  paused: boolean
  scrolled: boolean
  expanded: boolean
  hidden: boolean
}

export function clientFilterToLiveTailFilter(f: FieldFilter): LiveTailFieldFilter {
  return { field: f.field, value: f.value, negate: f.negated }
}

export function activeFiltersToLiveTailFilters(filters: FieldFilter[]): LiveTailFieldFilter[] {
  return filters
    .filter((f) => f.enabled)
    .map(clientFilterToLiveTailFilter)
}
