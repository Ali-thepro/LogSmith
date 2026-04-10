import { useState, useCallback } from 'react'
import { Loader2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { LogRow } from './LogRow'
import { LogRowExpanded } from './LogRowExpanded'
import type { LogEntry } from '@/types'

interface LogListProps {
  logs: LogEntry[]
  hasMore: boolean
  loading: boolean
  loadingMore: boolean
  error: string | null
  onLoadMore: () => void
  wrapLines: boolean
  displayMs: boolean
  onAddFilter: (field: string, value: string) => void
}

export function LogList({
  logs,
  hasMore,
  loading,
  loadingMore,
  error,
  onLoadMore,
  wrapLines,
  displayMs,
  onAddFilter,
}: LogListProps) {
  const [expandedId, setExpandedId] = useState<string | null>(null)

  const handleToggleExpand = useCallback((id: string) => {
    setExpandedId((prev) => (prev === id ? null : id))
  }, [])

  if (loading) {
    return (
      <div className="flex items-center justify-center py-16">
        <Loader2 className="h-6 w-6 animate-spin text-muted-foreground" />
      </div>
    )
  }

  if (error) {
    return (
      <div className="flex items-center justify-center py-16 text-sm text-destructive">
        Failed to load logs: {error}
      </div>
    )
  }

  if (logs.length === 0) {
    return (
      <div className="flex items-center justify-center py-16 text-sm text-muted-foreground">
        No logs found for the selected time range and filters
      </div>
    )
  }

  return (
    <div>
      {logs.map((entry) => {
        const isExpanded = expandedId === entry.id
        return (
          <div key={entry.id}>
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
                onClose={() => setExpandedId(null)}
              />
            )}
          </div>
        )
      })}
      {hasMore && (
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
