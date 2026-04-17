import { useState, useRef } from 'react'
import { Clock, Server } from 'lucide-react'
import { Label } from '@/components/ui/label'
import { Input } from '@/components/ui/input'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group'
import type { TimestampSource } from '@/types'

interface TimestampConfigProps {
  timestampField: string
  timestampFormat: string
  timestampSource: TimestampSource
  onFieldChange: (field: string) => void
  onFormatChange: (format: string) => void
  onSourceChange: (source: TimestampSource) => void
  availableFields: string[]
}

const COMMON_FORMATS = [
  { value: 'ISO8601', label: 'ISO 8601' },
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
  timestampSource,
  onFieldChange,
  onFormatChange,
  onSourceChange,
  availableFields,
}: TimestampConfigProps) {
  const isKnownFormat = COMMON_FORMATS.some((f) => f.value === timestampFormat)
  const [isCustomMode, setIsCustomMode] = useState(!isKnownFormat && timestampFormat !== '')
  const savedCustomFormatRef = useRef(isCustomMode ? timestampFormat : '')

  const selectValue = isCustomMode ? '__custom__' : (timestampFormat || '__none__')

  return (
    <div className="space-y-4">
      <ToggleGroup
        type="single"
        value={timestampSource}
        onValueChange={(v) => {
          if (v) onSourceChange(v as TimestampSource)
        }}
        className="justify-start"
      >
        <ToggleGroupItem
          value="INGEST_TIME"
          aria-label="Use ingest time"
          className="data-[state=on]:bg-primary data-[state=on]:text-primary-foreground gap-1.5 px-3"
        >
          <Server className="h-3.5 w-3.5" />
          Use ingest time
        </ToggleGroupItem>
        <ToggleGroupItem
          value="FIELD"
          aria-label="Extract from log field"
          className="data-[state=on]:bg-primary data-[state=on]:text-primary-foreground gap-1.5 px-3"
        >
          <Clock className="h-3.5 w-3.5" />
          Extract from log field
        </ToggleGroupItem>
      </ToggleGroup>

      {timestampSource === 'INGEST_TIME' ? (
        <p className="text-xs text-muted-foreground">
          Logs will be timestamped with the time LogSmith receives them. No field extraction needed.
        </p>
      ) : (
        <>
          <p className="text-xs text-muted-foreground">
            Choose which parsed field contains the log timestamp. Pick a known format, or select Auto to infer during validation.
          </p>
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
                value={selectValue}
                onValueChange={(v) => {
                  if (v === '__custom__') {
                    setIsCustomMode(true)
                    onFormatChange(savedCustomFormatRef.current)
                  } else if (v === '__none__') {
                    setIsCustomMode(false)
                    onFormatChange('')
                  } else {
                    if (isCustomMode) {
                      savedCustomFormatRef.current = timestampFormat
                    }
                    setIsCustomMode(false)
                    onFormatChange(v)
                  }
                }}
              >
                <SelectTrigger>
                  <SelectValue placeholder="Select format" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="__none__">Auto</SelectItem>
                  {COMMON_FORMATS.map((f) => (
                    <SelectItem key={f.value} value={f.value}>
                      {f.label}
                    </SelectItem>
                  ))}
                  <SelectItem value="__custom__">Custom...</SelectItem>
                </SelectContent>
              </Select>
              {isCustomMode && (
                <Input
                  value={timestampFormat}
                  onChange={(e) => {
                    savedCustomFormatRef.current = e.target.value
                    onFormatChange(e.target.value)
                  }}
                  placeholder="Custom format pattern"
                  className="mt-2"
                />
              )}
            </div>
          </div>
        </>
      )}
    </div>
  )
}
