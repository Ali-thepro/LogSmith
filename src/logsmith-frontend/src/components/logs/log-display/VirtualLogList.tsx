import { useCallback, useEffect, useRef, useState } from 'react'
import { useVirtualizer } from '@tanstack/react-virtual'
import { Loader2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { LogRow } from './LogRow'
import { LogRowExpanded } from './LogRowExpanded'
import type { LogEntry } from '@/types'

export type VirtualLogListMode = 'search' | 'live'

interface VirtualLogListProps {
  logs: LogEntry[]
  mode: VirtualLogListMode
  wrapLines: boolean
  displayMs: boolean
  onAddFilter: (field: string, value: string) => void
  // Search-mode only:
  hasMore?: boolean
  loadingMore?: boolean
  onLoadMore?: () => void
  // Live-mode only:
  onScrolledChange?: (scrolled: boolean) => void
  onExpandedChange?: (expanded: boolean) => void
  scrollToTopSignal?: number
}

const ESTIMATED_ROW_HEIGHT = 26
const LIVE_TOP_THRESHOLD_PX = 8

export function VirtualLogList({
  logs,
  mode,
  wrapLines,
  displayMs,
  onAddFilter,
  hasMore = false,
  loadingMore = false,
  onLoadMore,
  onScrolledChange,
  onExpandedChange,
  scrollToTopSignal,
}: VirtualLogListProps) {
  const parentRef = useRef<HTMLDivElement>(null)
  const [expandedId, setExpandedId] = useState<string | null>(null)
  const followTopRef = useRef(true)

  const rowVirtualizer = useVirtualizer({
    count: logs.length,
    getScrollElement: () => parentRef.current,
    estimateSize: () => ESTIMATED_ROW_HEIGHT,
    overscan: 20,
    measureElement: (el) => el.getBoundingClientRect().height,
    getItemKey: (index) => logs[index]?.id ?? index,
  })

  const handleToggleExpand = useCallback(
    (id: string) => {
      setExpandedId((prev) => {
        const next = prev === id ? null : id
        onExpandedChange?.(next !== null)
        return next
      })
    },
    [onExpandedChange],
  )

  // Live-mode scroll-lock: any scroll away from top freezes the stream.
  useEffect(() => {
    if (mode !== 'live') return
    const el = parentRef.current
    if (!el) return

    followTopRef.current = el.scrollTop <= LIVE_TOP_THRESHOLD_PX
    onScrolledChange?.(!followTopRef.current)

    const onScroll = () => {
      followTopRef.current = el.scrollTop <= LIVE_TOP_THRESHOLD_PX
      onScrolledChange?.(!followTopRef.current)
    }
    el.addEventListener('scroll', onScroll, { passive: true })
    return () => el.removeEventListener('scroll', onScroll)
  }, [mode, onScrolledChange])

  // Keep viewport pinned to latest rows while user remains near the top.
  useEffect(() => {
    if (mode !== 'live') return
    const el = parentRef.current
    if (!el) return
    if (!followTopRef.current) return

    el.scrollTop = 0
    onScrolledChange?.(false)
  }, [logs.length, mode, onScrolledChange])

  useEffect(() => {
    if (mode !== 'live') return
    if (scrollToTopSignal === undefined) return

    const el = parentRef.current
    if (!el) return

    if (typeof el.scrollTo === 'function') {
      el.scrollTo({ top: 0 })
    } else {
      el.scrollTop = 0
    }
    followTopRef.current = true
    onScrolledChange?.(false)
  }, [mode, onScrolledChange, scrollToTopSignal])

  const items = rowVirtualizer.getVirtualItems()

  return (
    <div ref={parentRef} className="absolute inset-0 overflow-auto">
      {logs.length === 0 ? (
        <div className="flex items-center justify-center py-16 text-sm text-muted-foreground">
          {mode === 'live'
            ? 'Streaming · waiting for logs'
            : 'No logs found for the selected time range and filters'}
        </div>
      ) : (
        <div
          style={{
            height: rowVirtualizer.getTotalSize(),
            width: '100%',
            position: 'relative',
          }}
        >
          {items.map((virtualRow) => {
            const entry = logs[virtualRow.index]
            if (!entry) return null
            const isExpanded = expandedId === entry.id
            return (
              <div
                key={virtualRow.key}
                data-index={virtualRow.index}
                ref={rowVirtualizer.measureElement}
                style={{
                  position: 'absolute',
                  top: 0,
                  left: 0,
                  width: '100%',
                  transform: `translateY(${virtualRow.start}px)`,
                }}
              >
                <LogRow
                  entry={entry}
                  isExpanded={isExpanded}
                  onToggleExpand={handleToggleExpand}
                  wrapLines={wrapLines}
                  displayMs={displayMs}
                />
                {isExpanded && (
                  <LogRowExpanded
                    entry={entry}
                    onAddFilter={onAddFilter}
                    onClose={() => {
                      setExpandedId(null)
                      onExpandedChange?.(false)
                    }}
                  />
                )}
              </div>
            )
          })}
        </div>
      )}
      {mode === 'search' && hasMore && (
        <div className="flex items-center justify-center py-3">
          <Button
            variant="outline"
            size="sm"
            className="text-xs gap-1.5"
            onClick={onLoadMore}
            disabled={loadingMore}
          >
            {loadingMore ? (
              <>
                <Loader2 className="h-3.5 w-3.5 animate-spin" />
                Loading...
              </>
            ) : (
              'Load more'
            )}
          </Button>
        </div>
      )}
    </div>
  )
}
