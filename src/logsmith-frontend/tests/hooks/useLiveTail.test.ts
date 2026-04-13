import { act, renderHook, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type {
  LiveTailEvent,
  LiveTailRequest,
} from '@/types/live-tail.types'
import type { LogEntry } from '@/types'

type Handlers = {
  onOpen?: () => void
  onEvent: (event: LiveTailEvent) => void
  onError: (err: unknown) => void
  onClose?: () => void
}

const openMock = vi.fn()
const postMock = vi.fn().mockResolvedValue(undefined)
let currentHandlers: Handlers | null = null
const closeSpy = vi.fn()

vi.mock('@/lib/api/services/live-tail.service', () => ({
  openLiveTail: (req: LiveTailRequest, handlers: Handlers) => {
    openMock(req, handlers)
    currentHandlers = handlers
    return { close: closeSpy }
  },
  postLiveTailQuery: (...args: unknown[]) => postMock(...args),
}))

// Import AFTER the mock is set up.
import { useLiveTail } from '@/hooks/logs/useLiveTail'

function makeLog(id: string, message: string, level = 'INFO'): LogEntry {
  return {
    id,
    timestamp: new Date().toISOString(),
    level,
    message,
    raw: `${level} ${message}`,
    fields: {},
  }
}

function push(event: LiveTailEvent) {
  if (!currentHandlers) throw new Error('no handlers registered')
  act(() => currentHandlers!.onEvent(event))
}

beforeEach(() => {
  openMock.mockClear()
  postMock.mockClear()
  closeSpy.mockClear()
  currentHandlers = null
  // Stable rAF for batching tests.
  vi.stubGlobal('requestAnimationFrame', (cb: FrameRequestCallback) => {
    return setTimeout(() => cb(0), 0) as unknown as number
  })
  vi.stubGlobal('cancelAnimationFrame', (id: number) => clearTimeout(id))
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('useLiveTail', () => {
  it('opens a connection when enabled and transitions to streaming on ready', async () => {
    const { result } = renderHook(() =>
      useLiveTail({
        enabled: true,
        request: { serviceId: 'svc-a' },
        expanded: false,
      }),
    )

    expect(openMock).toHaveBeenCalledTimes(1)
    expect(result.current.status).toBe('connecting')

    push({ type: 'ready', data: { streamId: 'stream-1' } })

    expect(result.current.status).toBe('streaming')
    expect(result.current.streamId).toBe('stream-1')
  })

  it('buffers log events newest-first and caps at 1000', async () => {
    const { result } = renderHook(() =>
      useLiveTail({
        enabled: true,
        request: { serviceId: 'svc-a' },
        expanded: false,
      }),
    )
    push({ type: 'ready', data: { streamId: 's' } })

    for (let i = 0; i < 1100; i++) {
      push({ type: 'log', data: makeLog(`id-${i}`, `m${i}`) })
    }

    await waitFor(() => expect(result.current.logs.length).toBe(1000))
    // Newest-first ordering: most recent id-1099 is at index 0.
    expect(result.current.logs[0].id).toBe('id-1099')
    expect(result.current.logs[999].id).toBe('id-100')
  })

  it('freezes on pause and accumulates pending count', async () => {
    const { result } = renderHook(() =>
      useLiveTail({
        enabled: true,
        request: { serviceId: 'svc-a' },
        expanded: false,
      }),
    )
    push({ type: 'ready', data: { streamId: 's' } })

    act(() => result.current.pause())

    for (let i = 0; i < 5; i++) {
      push({ type: 'log', data: makeLog(`p-${i}`, `m${i}`) })
    }

    // Pending rows should not have flushed while paused.
    await new Promise((r) => setTimeout(r, 10))
    expect(result.current.logs.length).toBe(0)
    expect(result.current.pendingCount).toBe(5)

    act(() => result.current.resume())
    await waitFor(() => expect(result.current.logs.length).toBe(5))
    expect(result.current.pendingCount).toBe(0)
  })

  it('freezes when row expanded (expanded=true)', async () => {
    const { rerender, result } = renderHook(
      ({ expanded }: { expanded: boolean }) =>
        useLiveTail({
          enabled: true,
          request: { serviceId: 'svc-a' },
          expanded,
        }),
      { initialProps: { expanded: false } },
    )
    push({ type: 'ready', data: { streamId: 's' } })

    rerender({ expanded: true })
    push({ type: 'log', data: makeLog('x1', 'm1') })
    await new Promise((r) => setTimeout(r, 10))
    expect(result.current.logs.length).toBe(0)
    expect(result.current.pendingCount).toBe(1)

    rerender({ expanded: false })
    await waitFor(() => expect(result.current.logs.length).toBe(1))
  })

  it('clear empties buffer without disconnecting', async () => {
    const { result } = renderHook(() =>
      useLiveTail({
        enabled: true,
        request: { serviceId: 'svc-a' },
        expanded: false,
      }),
    )
    push({ type: 'ready', data: { streamId: 's' } })
    for (let i = 0; i < 10; i++) {
      push({ type: 'log', data: makeLog(`c-${i}`, `m${i}`) })
    }
    await waitFor(() => expect(result.current.logs.length).toBe(10))

    act(() => result.current.clear())

    expect(result.current.logs.length).toBe(0)
    expect(closeSpy).not.toHaveBeenCalled()
  })

  it('POSTs sidechannel update when filters change while stream is open', async () => {
    const { rerender } = renderHook(
      ({ req }: { req: LiveTailRequest }) =>
        useLiveTail({
          enabled: true,
          request: req,
          expanded: false,
        }),
      {
        initialProps: {
          req: {
            serviceId: 'svc-a',
            query: 'level:INFO',
            levels: [] as string[],
            fieldFilters: [],
          } as LiveTailRequest,
        },
      },
    )
    push({ type: 'ready', data: { streamId: 'stream-42' } })
    postMock.mockClear()

    rerender({
      req: {
        serviceId: 'svc-a',
        query: 'level:ERROR',
        levels: ['ERROR'],
        fieldFilters: [],
      } as LiveTailRequest,
    })

    await waitFor(() => expect(postMock).toHaveBeenCalledTimes(1))
    const [id, update] = postMock.mock.calls[0]
    expect(id).toBe('stream-42')
    expect(update).toMatchObject({ query: 'level:ERROR', levels: ['ERROR'] })
  })

  it('transitions to error status on error event', async () => {
    const { result } = renderHook(() =>
      useLiveTail({
        enabled: true,
        request: { serviceId: 'svc-a' },
        expanded: false,
      }),
    )
    push({ type: 'ready', data: { streamId: 's' } })

    push({
      type: 'error',
      data: { reason: 'kafka-unavailable', message: 'Kafka down' },
    })

    expect(result.current.status).toBe('error')
    expect(result.current.error).toBe('Kafka down')
  })

  it('closes the connection on unmount', async () => {
    const { unmount } = renderHook(() =>
      useLiveTail({
        enabled: true,
        request: { serviceId: 'svc-a' },
        expanded: false,
      }),
    )
    unmount()
    expect(closeSpy).toHaveBeenCalled()
  })

  it('does not open a connection when disabled', () => {
    renderHook(() =>
      useLiveTail({
        enabled: false,
        request: { serviceId: 'svc-a' },
        expanded: false,
      }),
    )
    expect(openMock).not.toHaveBeenCalled()
  })
})
