import { useEffect, useState } from 'react'
import { Clock } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { TIME_PRESETS } from './time-presets'
import { cn } from '@/lib/utils'
import type { TimeRange, TimeRangePreset } from '@/types'

interface TimeRangePickerProps {
  timeRange: TimeRange
  onTimeRangeChange: (range: TimeRange) => void
  bounds?: { from: string; to: string } | null
  hidePresets?: boolean
  disableAbsoluteRange?: boolean
  disabledReason?: string
  disabled?: boolean
}

function toDatetimeLocal(iso: string): string {
  try {
    const d = new Date(iso)
    const pad = (n: number) => String(n).padStart(2, '0')
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
  } catch {
    return ''
  }
}

function formatLabel(timeRange: TimeRange): string {
  if (timeRange.preset !== 'custom') {
    const preset = TIME_PRESETS.find((p) => p.value === timeRange.preset)
    return preset?.label ?? timeRange.preset
  }
  try {
    const from = new Date(timeRange.from)
    const to = new Date(timeRange.to)
    const fmt = (d: Date) => {
      const mo = d.toLocaleString('en', { month: 'short' })
      return `${mo} ${d.getDate()} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
    }
    return `${fmt(from)} \u2014 ${fmt(to)}`
  } catch {
    return 'Custom'
  }
}

export function TimeRangePicker({
  timeRange,
  onTimeRangeChange,
  bounds = null,
  hidePresets = false,
  disableAbsoluteRange = false,
  disabledReason,
  disabled = false,
}: TimeRangePickerProps) {
  const [open, setOpen] = useState(false)
  const [customFrom, setCustomFrom] = useState(() => toDatetimeLocal(timeRange.from))
  const [customTo, setCustomTo] = useState(() => toDatetimeLocal(timeRange.to))

  useEffect(() => {
    /* eslint-disable react-hooks/set-state-in-effect -- keep editable local inputs synced with external range */
    setCustomFrom(toDatetimeLocal(timeRange.from))
    setCustomTo(toDatetimeLocal(timeRange.to))
    /* eslint-enable react-hooks/set-state-in-effect */
  }, [timeRange.from, timeRange.to])

  const clampToBounds = (fromIso: string, toIso: string) => {
    if (!bounds) return { from: fromIso, to: toIso }
    const minFrom = new Date(bounds.from).getTime()
    const maxTo = new Date(bounds.to).getTime()
    const clampedFrom = Math.min(Math.max(new Date(fromIso).getTime(), minFrom), maxTo)
    const clampedTo = Math.min(Math.max(new Date(toIso).getTime(), minFrom), maxTo)
    if (clampedFrom <= clampedTo) {
      return { from: new Date(clampedFrom).toISOString(), to: new Date(clampedTo).toISOString() }
    }
    return { from: bounds.from, to: bounds.to }
  }

  const handlePreset = (preset: TimeRangePreset) => {
    onTimeRangeChange({ from: '', to: '', preset })
    setOpen(false)
  }

  const handleApplyCustom = () => {
    if (!customFrom || !customTo) return
    const clamped = clampToBounds(
      new Date(customFrom).toISOString(),
      new Date(customTo).toISOString()
    )
    onTimeRangeChange({ ...clamped, preset: 'custom' })
    setOpen(false)
  }

  return (
    <Popover open={open} onOpenChange={(next) => { if (!disabled) setOpen(next) }}>
      <PopoverTrigger asChild>
        <Button variant="outline" size="sm" className="gap-1.5 shrink-0" disabled={disabled}>
          <Clock className="h-3.5 w-3.5" />
          <span className="text-xs">{formatLabel(timeRange)}</span>
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-64 p-0" align="end">
        <div className="p-3 border-b border-border space-y-2">
          <p className={cn(
            'text-xs font-medium text-muted-foreground',
            disableAbsoluteRange && 'opacity-60'
          )}>
            Absolute time range
          </p>
          {disableAbsoluteRange && disabledReason && (
            <p className="text-[11px] text-muted-foreground opacity-80">{disabledReason}</p>
          )}
          <div className="space-y-1.5">
            <label className="text-xs text-muted-foreground">From</label>
            <input
              type="datetime-local"
              value={customFrom}
              onChange={(e) => setCustomFrom(e.target.value)}
              disabled={disableAbsoluteRange}
              className="w-full rounded-md border border-input bg-background px-2 py-1 text-xs"
            />
          </div>
          <div className="space-y-1.5">
            <label className="text-xs text-muted-foreground">To</label>
            <input
              type="datetime-local"
              value={customTo}
              onChange={(e) => setCustomTo(e.target.value)}
              disabled={disableAbsoluteRange}
              className="w-full rounded-md border border-input bg-background px-2 py-1 text-xs"
            />
          </div>
          <Button
            size="sm"
            className={cn('w-full text-xs', disableAbsoluteRange && 'opacity-60')}
            onClick={handleApplyCustom}
            disabled={disableAbsoluteRange}
          >
            Apply time range
          </Button>
        </div>
        {!hidePresets && (
          <div className="p-1" style={{ maxHeight: '240px', overflowY: 'auto' }}>
            {TIME_PRESETS.map((p) => (
              <button
                key={p.value}
                type="button"
                onClick={() => handlePreset(p.value as TimeRangePreset)}
                className={cn(
                  'w-full text-left rounded-sm px-2 py-1.5 text-xs hover:bg-accent hover:text-accent-foreground',
                  timeRange.preset === p.value && 'bg-accent text-accent-foreground'
                )}
              >
                {p.label}
              </button>
            ))}
          </div>
        )}
      </PopoverContent>
    </Popover>
  )
}
