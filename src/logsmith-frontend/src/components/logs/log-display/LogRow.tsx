import { LogLevelBadge } from './LogLevelBadge'
import { cn } from '@/lib/utils'
import type { LogEntry } from '@/types'

interface LogRowProps {
  entry: LogEntry
  isExpanded: boolean
  onToggleExpand: (id: string) => void
  wrapLines: boolean
  displayMs: boolean
}

function formatTimestamp(ts: string | null, displayMs: boolean): string {
  if (!ts) return '\u2014'
  try {
    const d = new Date(ts)
    const h = String(d.getHours()).padStart(2, '0')
    const m = String(d.getMinutes()).padStart(2, '0')
    const s = String(d.getSeconds()).padStart(2, '0')
    if (displayMs) {
      const ms = String(d.getMilliseconds()).padStart(3, '0')
      return `${h}:${m}:${s}.${ms}`
    }
    return `${h}:${m}:${s}`
  } catch {
    return '\u2014'
  }
}

export function LogRow({ entry, isExpanded, onToggleExpand, wrapLines, displayMs }: LogRowProps) {
  const message = entry.message ?? entry.raw ?? ''

  return (
    <div
      className={cn(
        'flex items-start gap-2 px-2 py-1 border-b border-border font-mono text-xs cursor-pointer hover:bg-muted/50 transition-colors',
        isExpanded && 'bg-primary/10 border-l-4 border-l-primary !border-b-primary/30'
      )}
      onClick={() => onToggleExpand(entry.id)}
    >
      <span className="text-muted-foreground shrink-0 w-[80px]">
        {formatTimestamp(entry.timestamp, displayMs)}
      </span>
      {entry.level ? (
        <span className="shrink-0">
          <LogLevelBadge level={entry.level} />
        </span>
      ) : null}
      <span
        className={cn(
          'min-w-0 flex-1 font-mono',
          wrapLines ? 'whitespace-pre-wrap break-words' : 'truncate'
        )}
      >
        {message}
      </span>
    </div>
  )
}
