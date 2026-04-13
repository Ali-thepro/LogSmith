import { Pause, Play } from 'lucide-react'
import { Button } from '@/components/ui/button'

interface LivePauseResumeButtonProps {
  paused: boolean
  disabled?: boolean
  onToggle: () => void
}

export function LivePauseResumeButton({
  paused,
  disabled = false,
  onToggle,
}: LivePauseResumeButtonProps) {
  return (
    <Button
      variant="ghost"
      size="sm"
      className="h-7 w-7 p-0"
      onClick={onToggle}
      disabled={disabled}
      aria-label={paused ? 'Resume live tail' : 'Pause live tail'}
    >
      {paused ? <Play className="h-3.5 w-3.5" /> : <Pause className="h-3.5 w-3.5" />}
    </Button>
  )
}
