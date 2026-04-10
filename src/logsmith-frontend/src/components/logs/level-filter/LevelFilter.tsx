import { LOG_LEVEL_COLORS, LOG_LEVEL_ORDER } from '@/types'
import { cn } from '@/lib/utils'
import { Skeleton } from '@/components/ui/skeleton'

interface LevelFilterProps {
  levels: Record<string, number>
  activeLevels: string[]
  onToggleLevel: (level: string) => void
  loading: boolean
}

function formatCount(n: number): string {
  if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1)}M`
  if (n >= 1_000) return `${(n / 1_000).toFixed(n >= 10_000 ? 0 : 1)}K`
  return String(n)
}

export function LevelFilter({ levels, activeLevels, onToggleLevel, loading }: LevelFilterProps) {
  if (loading && Object.keys(levels).length === 0) {
    return (
      <div className="flex gap-1.5 px-3 py-1.5 shrink-0">
        {Array.from({ length: 5 }).map((_, i) => (
          <Skeleton key={i} className="h-6 w-20 rounded-full" />
        ))}
      </div>
    )
  }

  const allActive = activeLevels.length === 0

  return (
    <div className="flex gap-1.5 px-3 py-1.5 shrink-0">
      {LOG_LEVEL_ORDER.map((level) => {
        const count = levels[level]
        if (count === undefined) return null
        const isActive = allActive || activeLevels.includes(level)

        return (
          <button
            key={level}
            type="button"
            onClick={() => onToggleLevel(level)}
            className={cn(
              'inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-xs font-medium text-white cursor-pointer transition-opacity',
              !isActive && 'opacity-40'
            )}
            style={{ backgroundColor: LOG_LEVEL_COLORS[level] }}
          >
            {level} {formatCount(count)}
          </button>
        )
      })}
    </div>
  )
}
