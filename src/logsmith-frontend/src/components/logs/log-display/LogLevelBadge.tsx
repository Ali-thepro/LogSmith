import { Badge } from '@/components/ui/badge'
import { LOG_LEVEL_COLORS } from '@/types'
import { cn } from '@/lib/utils'

interface LogLevelBadgeProps {
  level: string | null
  className?: string
}

export function LogLevelBadge({ level, className }: LogLevelBadgeProps) {
  if (!level) {
    return (
      <Badge variant="secondary" className={cn('text-xs font-mono', className)}>
        UNKNOWN
      </Badge>
    )
  }

  const color = LOG_LEVEL_COLORS[level.toUpperCase()]

  return (
    <Badge
      className={cn('text-xs font-mono', className)}
      style={color ? { backgroundColor: color, color: '#fff', borderColor: 'transparent' } : undefined}
      variant={color ? 'default' : 'secondary'}
    >
      {level.toUpperCase()}
    </Badge>
  )
}
