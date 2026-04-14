import { fetchEventSource, EventStreamContentType } from '@microsoft/fetch-event-source'
import { apiClient } from '../client'
import type {
  LiveTailRequest,
  LiveTailQueryUpdate,
  LiveTailEvent,
} from '@/types/live-tail.types'

export interface LiveTailHandlers {
  onOpen?: () => void
  onEvent: (event: LiveTailEvent) => void
  onError: (error: unknown) => void
  onClose?: () => void
}

export interface LiveTailConnection {
  close: () => void
}

class RetriableError extends Error {}
class FatalError extends Error {}

let tokenGetter: (() => string | null) | null = null
let tenantGetter: (() => string | null) | null = null
let postgresTenantGetter: (() => string | null) | null = null

export function registerLiveTailTokenGetter(getter: () => string | null) {
  tokenGetter = getter
}

export function registerLiveTailTenantGetter(getter: () => string | null) {
  tenantGetter = getter
}

export function registerLiveTailPostgresTenantGetter(getter: () => string | null) {
  postgresTenantGetter = getter
}

function buildUrl(request: LiveTailRequest): string {
  const params = new URLSearchParams()
  params.set('serviceId', request.serviceId)
  if (request.query) params.set('query', request.query)
  if (request.levels?.length) params.set('levels', request.levels.join(','))
  if (request.fieldFilters?.length) {
    params.set('fieldFilters', JSON.stringify(request.fieldFilters))
  }
  return `/api/search/live-tail?${params.toString()}`
}

function parseEvent(type: string, rawData: string): LiveTailEvent | null {
  try {
    const data = rawData ? JSON.parse(rawData) : {}
    switch (type) {
      case 'ready':
      case 'log':
      case 'error':
      case 'auth-expiring':
      case 'idle-timeout':
        return { type, data } as LiveTailEvent
      default:
        return null
    }
  } catch {
    return null
  }
}

export function openLiveTail(
  request: LiveTailRequest,
  handlers: LiveTailHandlers,
): LiveTailConnection {
  const controller = new AbortController()

  fetchEventSource(buildUrl(request), {
    signal: controller.signal,
    openWhenHidden: true,
    headers: (() => {
      const headers: Record<string, string> = {
        Accept: 'text/event-stream',
      }
      const token = tokenGetter?.()
      if (token) headers.Authorization = `Bearer ${token}`
      const tenantId = tenantGetter?.()
      if (tenantId) headers['X-Tenant-Id'] = tenantId
      const pgTenantId = postgresTenantGetter?.()
      if (pgTenantId) headers['X-Postgres-Tenant-Id'] = pgTenantId
      return headers
    })(),
    async onopen(response) {
      if (response.ok && response.headers.get('content-type')?.includes(EventStreamContentType)) {
        handlers.onOpen?.()
        return
      }
      if (response.status === 429) {
        const body = await response.json().catch(() => null)
        const limit = body?.limit ?? 3
        throw new FatalError(`Too many live tails open - close some tabs first (limit: ${limit})`)
      }
      if (response.status === 401) {
        throw new FatalError('Session expired - please refresh the page to re-authenticate')
      }
      if (response.status >= 400 && response.status < 500) {
        const body = await response.json().catch(() => null)
        const message = body?.message ?? `Unexpected error (${response.status})`
        throw new FatalError(message)
      }
      throw new RetriableError(`Live tail transient error ${response.status}`)
    },
    onmessage(msg) {
      const type = msg.event || 'message'
      const parsed = parseEvent(type, msg.data)
      if (parsed) handlers.onEvent(parsed)
    },
    onclose() {
      handlers.onClose?.()
      throw new FatalError('connection closed')
    },
    onerror(err) {
      if (err instanceof FatalError) {
        throw err
      }
      handlers.onError(err)
    },
  }).catch((err) => {
    if (controller.signal.aborted) return
    if (err instanceof FatalError && err.message === 'connection closed') return
    handlers.onError(err)
  })

  return {
    close: () => controller.abort(),
  }
}

export async function postLiveTailQuery(
  streamId: string,
  update: LiveTailQueryUpdate,
): Promise<void> {
  try {
    await apiClient.post(`/search/live-tail/${streamId}/query`, update)
  } catch (err: unknown) {
    const axiosErr = err as { response?: { status?: number } }
    if (axiosErr.response?.status === 404) {
      return
    }
    throw err
  }
}
