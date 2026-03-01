import { Label } from '@/components/ui/label'
import { Input } from '@/components/ui/input'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'

interface TimestampConfigProps {
  timestampField: string
  timestampFormat: string
  onFieldChange: (field: string) => void
  onFormatChange: (format: string) => void
  availableFields: string[]
}

const COMMON_FORMATS = [
  { value: 'ISO8601', label: 'ISO 8601 (auto)' },
  { value: 'yyyy-MM-dd HH:mm:ss', label: 'yyyy-MM-dd HH:mm:ss' },
  { value: 'yyyy-MM-dd\'T\'HH:mm:ss.SSSZ', label: 'yyyy-MM-ddTHH:mm:ss.SSSZ' },
  { value: 'dd/MMM/yyyy:HH:mm:ss Z', label: 'dd/MMM/yyyy:HH:mm:ss Z (Apache)' },
  { value: 'MMM dd HH:mm:ss', label: 'MMM dd HH:mm:ss (Syslog)' },
  { value: 'epoch_seconds', label: 'Unix Epoch (seconds)' },
  { value: 'epoch_millis', label: 'Unix Epoch (milliseconds)' },
]

export function TimestampConfig({
  timestampField,
  timestampFormat,
  onFieldChange,
  onFormatChange,
  availableFields,
}: TimestampConfigProps) {
  const isCustomFormat = !COMMON_FORMATS.some((f) => f.value === timestampFormat) && timestampFormat !== ''

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-2 gap-4">
        <div className="space-y-2">
          <Label>Timestamp Field</Label>
          {availableFields.length > 0 ? (
            <Select value={timestampField} onValueChange={onFieldChange}>
              <SelectTrigger>
                <SelectValue placeholder="Select field" />
              </SelectTrigger>
              <SelectContent>
                {availableFields.map((field) => (
                  <SelectItem key={field} value={field}>
                    {field}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          ) : (
            <Input
              value={timestampField}
              onChange={(e) => onFieldChange(e.target.value)}
              placeholder="e.g., timestamp, @timestamp"
            />
          )}
        </div>

        <div className="space-y-2">
          <Label>Timestamp Format</Label>
          <Select
            value={isCustomFormat ? '__custom__' : timestampFormat || '__none__'}
            onValueChange={(v) => {
              if (v === '__custom__') onFormatChange('')
              else if (v === '__none__') onFormatChange('')
              else onFormatChange(v)
            }}
          >
            <SelectTrigger>
              <SelectValue placeholder="Select format" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="__none__">None</SelectItem>
              {COMMON_FORMATS.map((f) => (
                <SelectItem key={f.value} value={f.value}>
                  {f.label}
                </SelectItem>
              ))}
              <SelectItem value="__custom__">Custom...</SelectItem>
            </SelectContent>
          </Select>
          {isCustomFormat && (
            <Input
              value={timestampFormat}
              onChange={(e) => onFormatChange(e.target.value)}
              placeholder="Custom format pattern"
              className="mt-2"
            />
          )}
        </div>
      </div>
    </div>
  )
}
