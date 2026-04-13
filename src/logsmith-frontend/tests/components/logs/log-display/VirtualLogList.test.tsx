import { render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { VirtualLogList } from '@/components/logs/log-display/VirtualLogList'
import type { LogEntry } from '@/types'

function makeLogs(n: number): LogEntry[] {
  return Array.from({ length: n }, (_, i) => ({
    id: `log-${i}`,
    timestamp: new Date().toISOString(),
    level: 'INFO',
    message: `message ${i}`,
    raw: `INFO message ${i}`,
    fields: {},
  }))
}

describe('VirtualLogList', () => {
  it('renders empty-state copy in search mode', () => {
    render(
      <VirtualLogList
        logs={[]}
        mode="search"
        wrapLines={false}
        displayMs={false}
        onAddFilter={() => {}}
      />,
    )
    expect(screen.getByText(/No logs found/)).toBeInTheDocument()
  })

  it('renders live waiting-state copy in live mode when empty', () => {
    render(
      <VirtualLogList
        logs={[]}
        mode="live"
        wrapLines={false}
        displayMs={false}
        onAddFilter={() => {}}
      />,
    )
    expect(screen.getByText(/Streaming.*waiting/i)).toBeInTheDocument()
  })

  it('renders Load more button in search mode when hasMore', () => {
    const onLoadMore = vi.fn()
    render(
      <VirtualLogList
        logs={makeLogs(5)}
        mode="search"
        wrapLines={false}
        displayMs={false}
        onAddFilter={() => {}}
        hasMore
        onLoadMore={onLoadMore}
      />,
    )
    expect(screen.getByRole('button', { name: /load more/i })).toBeInTheDocument()
  })

  it('does not render Load more in live mode', () => {
    render(
      <VirtualLogList
        logs={makeLogs(5)}
        mode="live"
        wrapLines={false}
        displayMs={false}
        onAddFilter={() => {}}
        hasMore
      />,
    )
    expect(screen.queryByRole('button', { name: /load more/i })).toBeNull()
  })
})
