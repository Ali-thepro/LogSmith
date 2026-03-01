import { Wand2, Loader2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Textarea } from '@/components/ui/textarea'
import { Label } from '@/components/ui/label'

interface SampleLogsInputProps {
  value: string
  onChange: (value: string) => void
  onAutoDetect: () => void
  detecting: boolean
  lineCount: number
}

export function SampleLogsInput({
  value,
  onChange,
  onAutoDetect,
  detecting,
  lineCount,
}: SampleLogsInputProps) {
  return (
    <div className="space-y-2">
      <div className="flex items-center justify-between">
        <Label>Sample Logs</Label>
        <span className="text-xs text-muted-foreground">
          {lineCount} {lineCount === 1 ? 'line' : 'lines'} (max 50)
        </span>
      </div>
      <Textarea
        placeholder="Paste sample log lines here, one per line..."
        className="font-mono text-sm min-h-[120px] resize-y"
        value={value}
        onChange={(e) => onChange(e.target.value)}
      />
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
