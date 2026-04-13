import { Loader2 } from 'lucide-react'
import { VirtualLogList } from './VirtualLogList'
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

  return (
    <VirtualLogList
      logs={logs}
      mode="search"
      wrapLines={wrapLines}
      displayMs={displayMs}
      onAddFilter={onAddFilter}
      hasMore={hasMore}
      loadingMore={loadingMore}
      onLoadMore={onLoadMore}
    />
  )
}
