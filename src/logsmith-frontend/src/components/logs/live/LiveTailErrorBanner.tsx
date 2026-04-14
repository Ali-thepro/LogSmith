import { AlertCircle, RefreshCw } from 'lucide-react'
import { Button } from '@/components/ui/button'

interface LiveTailErrorBannerProps {
  kind: 'error' | 'timed-out'
  message: string
  onReconnect: () => void
}

export function LiveTailErrorBanner({
  kind,
  message,
  onReconnect,
}: LiveTailErrorBannerProps) {
  return (
    <div className="flex items-center gap-2 px-3 py-2 bg-destructive/10 border-b border-destructive/40 text-xs text-destructive">
      <AlertCircle className="h-3.5 w-3.5 shrink-0" />
      <span className="flex-1">
        {kind === 'timed-out'
          ? 'Live tail timed out due to inactivity.'
          : `Live tail error: ${message}`}
      </span>
      <Button
        variant="outline"
        size="sm"
        className="h-6 gap-1.5 text-xs"
        onClick={onReconnect}
      >
        <RefreshCw className="h-3 w-3" />
        Reconnect
      </Button>
    </div>
  )
}
