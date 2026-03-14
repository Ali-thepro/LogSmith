import { Wand2, Loader2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Textarea } from '@/components/ui/textarea'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Switch } from '@/components/ui/switch'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import type { LogFormat } from '@/types'

type MultilinePreset = 'timestamp' | 'syslog' | 'custom'

interface SampleLogsInputProps {
  value: string
  onChange: (value: string) => void
  onAutoDetect: () => void
  detecting: boolean
  lineCount: number
  format: LogFormat | null
  multilineEnabled: boolean
  onMultilineEnabledChange: (enabled: boolean) => void
  multilinePreset: MultilinePreset
  onMultilinePresetChange: (preset: MultilinePreset) => void
  multilinePattern: string
  onMultilinePatternChange: (pattern: string) => void
}

export function SampleLogsInput({
  value,
  onChange,
  onAutoDetect,
  detecting,
  lineCount,
  format,
  multilineEnabled,
  onMultilineEnabledChange,
  multilinePreset,
  onMultilinePresetChange,
  multilinePattern,
  onMultilinePatternChange,
}: SampleLogsInputProps) {
  const isJson = format === 'JSON'
  return (
    <div className="space-y-2">
      <div className="flex items-center justify-between">
        <Label>Sample Logs</Label>
        <span className="text-xs text-muted-foreground">
          {lineCount} {lineCount === 1 ? 'entry' : 'entries'} (max 50)
        </span>
      </div>
      <Textarea
        placeholder={multilineEnabled
          ? 'Paste multi-line logs here. Lines matching the boundary pattern start a new entry...'
          : 'Paste sample log lines here, one per line...'}
        className="font-mono text-sm min-h-[120px] resize-y break-all [overflow-wrap:anywhere]"
        value={value}
        onChange={(e) => onChange(e.target.value)}
      />

      {!isJson && (
        <div className="flex items-center gap-4">
          <div className="flex items-center gap-2">
            <Switch
              id="multiline-toggle"
              checked={multilineEnabled}
              onCheckedChange={onMultilineEnabledChange}
            />
            <Label htmlFor="multiline-toggle" className="text-xs cursor-pointer">
              Multi-line logs
            </Label>
          </div>

          {multilineEnabled && (
            <div className="flex-1 space-y-1.5">
              <Select value={multilinePreset} onValueChange={(v) => onMultilinePresetChange(v as MultilinePreset)}>
                <SelectTrigger className="h-7 text-xs">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="timestamp">Timestamp (most languages)</SelectItem>
                  <SelectItem value="syslog">Syslog (month-based)</SelectItem>
                  <SelectItem value="custom">Custom regex</SelectItem>
                </SelectContent>
              </Select>

              {multilinePreset === 'custom' && (
                <Input
                  value={multilinePattern}
                  onChange={(e) => onMultilinePatternChange(e.target.value)}
                  placeholder="^\\d{4}-\\d{2}-\\d{2}[T ]"
                  className="font-mono text-xs h-7"
                />
              )}

              <p className="text-[10px] text-muted-foreground">
                Lines matching this pattern start a new log entry. Stack traces and continuations are grouped with the preceding entry.
              </p>
            </div>
          )}
        </div>
      )}

      <Button
        type="button"
        variant="outline"
        size="sm"
        onClick={onAutoDetect}
        disabled={detecting || lineCount === 0}
      >
        {detecting ? (
          <Loader2 className="h-4 w-4 animate-spin" />
        ) : (
          <Wand2 className="h-4 w-4" />
        )}
        Auto-Detect Format
      </Button>
    </div>
  )
}
