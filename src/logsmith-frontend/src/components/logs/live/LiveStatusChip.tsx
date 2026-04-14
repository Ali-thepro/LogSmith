import { cn } from '@/lib/utils'
import type { LiveStatus } from '@/types/live-tail.types'

interface LiveStatusChipProps {
  status: LiveStatus
  emittedPerSecond: number
  bufferedCount: number
  bufferCap: number
}

export function LiveStatusChip({
  status,
  emittedPerSecond,
  bufferedCount,
  bufferCap,
}: LiveStatusChipProps) {
  const label = (() => {
    switch (status) {
      case 'idle':
        return 'Idle'
      case 'connecting':
        return 'Connecting…'
      case 'streaming':
        return bufferedCount === 0
          ? 'Streaming · waiting for logs'
          : `${bufferedCount}/${bufferCap} buffered · ${emittedPerSecond}/s`
      case 'paused':
        return 'Paused'
      case 'error':
        return 'Error'
      case 'timed-out':
        return 'Timed out'
    }
  })()

  const dotClass = cn(
    'inline-block h-2 w-2 rounded-full',
    status === 'streaming' && 'bg-green-500 animate-pulse',
    status === 'connecting' && 'bg-yellow-500 animate-pulse',
    status === 'paused' && 'bg-yellow-500',
    status === 'error' && 'bg-red-500',
    status === 'timed-out' && 'bg-orange-500',
    status === 'idle' && 'bg-muted-foreground',
  )

  return (
    <div className="flex items-center gap-1.5 text-xs text-muted-foreground font-mono">
      <span className={dotClass} />
      <span>{label}</span>
    </div>
  )
}
