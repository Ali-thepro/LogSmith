import { Radio } from 'lucide-react'
import { Button } from '@/components/ui/button'
import {
  Tooltip,
  TooltipContent,
  TooltipProvider,
  TooltipTrigger,
} from '@/components/ui/tooltip'
import { cn } from '@/lib/utils'

interface LiveToggleProps {
  enabled: boolean
  disabled?: boolean
  disabledReason?: string
  onToggle: () => void
}

export function LiveToggle({
  enabled,
  disabled = false,
  disabledReason,
  onToggle,
}: LiveToggleProps) {
  const button = (
    <Button
      variant={enabled ? 'default' : 'outline'}
      size="sm"
      className={cn(
        'h-8 gap-1.5 text-xs font-semibold',
        enabled && 'bg-red-600 hover:bg-red-700 text-white',
      )}
      onClick={onToggle}
      disabled={disabled}
      aria-pressed={enabled}
      aria-label={enabled ? 'Disable live tail' : 'Enable live tail'}
    >
      <Radio className={cn('h-3.5 w-3.5', enabled && 'animate-pulse')} />
      LIVE
    </Button>
  )

  if (disabled && disabledReason) {
    return (
      <TooltipProvider delayDuration={200}>
        <Tooltip>
          <TooltipTrigger asChild>
            <span>{button}</span>
          </TooltipTrigger>
          <TooltipContent>{disabledReason}</TooltipContent>
        </Tooltip>
      </TooltipProvider>
    )
  }

  return button
}
