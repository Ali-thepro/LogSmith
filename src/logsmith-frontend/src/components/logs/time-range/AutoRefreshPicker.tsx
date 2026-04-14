import { RefreshCw } from 'lucide-react'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { cn } from '@/lib/utils'
import type { AutoRefreshInterval } from '@/hooks/logs/useAutoRefresh'

interface AutoRefreshPickerProps {
  interval: AutoRefreshInterval
  onIntervalChange: (interval: AutoRefreshInterval) => void
  isPaused: boolean
  disabled?: boolean
  disabledReason?: string
}

export function AutoRefreshPicker({
  interval,
  onIntervalChange,
  isPaused,
  disabled = false,
  disabledReason,
}: AutoRefreshPickerProps) {
  const isActive = interval !== 'off'

  return (
    <div className="flex items-center gap-1 shrink-0" title={disabled ? disabledReason : undefined}>
      {isActive && !isPaused && (
        <RefreshCw className="h-3 w-3 animate-spin text-primary" />
      )}
      <Select
        value={interval}
        onValueChange={(v) => onIntervalChange(v as AutoRefreshInterval)}
        disabled={disabled}
      >
        <SelectTrigger className={cn('w-[70px] h-8 text-xs', isActive && 'text-primary border-primary/30')}>
          <SelectValue />
        </SelectTrigger>
        <SelectContent>
          <SelectItem value="off">Off</SelectItem>
          <SelectItem value="5s">5s</SelectItem>
          <SelectItem value="10s">10s</SelectItem>
          <SelectItem value="30s">30s</SelectItem>
          <SelectItem value="1m">1m</SelectItem>
          <SelectItem value="5m">5m</SelectItem>
        </SelectContent>
      </Select>
    </div>
  )
}
