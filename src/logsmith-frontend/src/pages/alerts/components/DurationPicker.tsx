import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

const DURATION_PRESETS = [
  { label: '1m', seconds: 60 },
  { label: '5m', seconds: 300 },
  { label: '15m', seconds: 900 },
  { label: '30m', seconds: 1800 },
  { label: '1h', seconds: 3600 },
  { label: '6h', seconds: 21600 },
  { label: '24h', seconds: 86400 },
] as const

function formatDuration(seconds: number): string {
  if (seconds >= 3600) {
    const hours = seconds / 3600
    return hours === 1 ? '1 hour' : `${hours} hours`
  }
  const minutes = seconds / 60
  if (minutes === 1) return '1 minute'
  if (Number.isInteger(minutes)) return `${minutes} minutes`
  return `${seconds} seconds`
}

interface DurationPickerProps {
  value: number
  onChange: (seconds: number) => void
  label: string
  error?: string
}

export function DurationPicker({ value, onChange, label, error }: DurationPickerProps) {
  const activePreset = DURATION_PRESETS.find(p => p.seconds === value)

  return (
    <div className="space-y-2">
      <Label>{label}</Label>
      <div className="flex flex-wrap gap-2">
        {DURATION_PRESETS.map((preset) => (
          <Button
            key={preset.seconds}
            type="button"
            variant={activePreset?.seconds === preset.seconds ? 'default' : 'outline'}
            size="sm"
            onClick={() => onChange(preset.seconds)}
          >
            {preset.label}
          </Button>
        ))}
      </div>
      <div className="flex items-center gap-2">
        <span className="text-sm text-muted-foreground">Custom:</span>
        <Input
          type="number"
          min={60}
          max={86400}
          value={value}
          onChange={(e) => {
            const val = parseInt(e.target.value, 10)
            if (!isNaN(val)) onChange(val)
          }}
          className="w-28"
        />
        <span className="text-sm text-muted-foreground">seconds</span>
      </div>
      <p className="text-sm text-muted-foreground">
        Currently: {formatDuration(value)}
      </p>
      {error && <p className="text-sm text-destructive">{error}</p>}
    </div>
  )
}
