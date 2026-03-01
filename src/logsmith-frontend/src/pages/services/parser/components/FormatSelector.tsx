import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group'
import { Label } from '@/components/ui/label'
import type { LogFormat } from '@/types'

interface FormatSelectorProps {
  value: LogFormat | null
  onChange: (value: LogFormat) => void
}

const formats: { value: LogFormat; label: string; description: string }[] = [
  { value: 'JSON', label: 'JSON', description: 'Structured JSON logs' },
  { value: 'GROK', label: 'Grok', description: 'Pattern-based parsing' },
  { value: 'REGEX', label: 'Regex', description: 'Custom regex extraction' },
]

export function FormatSelector({ value, onChange }: FormatSelectorProps) {
  return (
    <div className="space-y-2">
      <Label>Parser Type</Label>
      <ToggleGroup
        type="single"
        value={value ?? ''}
        onValueChange={(v) => {
          if (v) onChange(v as LogFormat)
        }}
        className="justify-start"
      >
        {formats.map((f) => (
          <ToggleGroupItem
            key={f.value}
            value={f.value}
            aria-label={f.label}
            className="data-[state=on]:bg-primary data-[state=on]:text-primary-foreground px-4"
          >
            {f.label}
          </ToggleGroupItem>
        ))}
      </ToggleGroup>
      {value && (
        <p className="text-xs text-muted-foreground">
          {formats.find((f) => f.value === value)?.description}
        </p>
      )}
    </div>
  )
}
