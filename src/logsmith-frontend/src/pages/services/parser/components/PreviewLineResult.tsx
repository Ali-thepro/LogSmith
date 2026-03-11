import { useState, useCallback, useMemo } from 'react'
import { ChevronDown, ChevronRight, CheckCircle2, XCircle, Clock, AlertTriangle, Copy } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import type { ParsedLogPreview } from '@/types'

export function formatGrokError(error: string): string {
  if (error.includes('Illegal repetition') || error.includes('PatternSyntaxException')) {
    const match = error.match(/Illegal repetition near index (\d+)/)
    if (match) {
      return `Grok pattern compilation error: invalid syntax near position ${match[1]}. Check for empty field names (e.g., %{PATTERN:} should be %{PATTERN:field_name} or %{PATTERN}).`
    }
    return 'Grok pattern compilation error: the pattern contains invalid regex syntax. Check your pattern and custom patterns.'
  }
  if (error.includes('No match found')) {
    return 'No match: the grok pattern did not match this log line.'
  }
  return error
}

interface PreviewLineResultProps {
  result: ParsedLogPreview
  showRedacted: boolean
  expanded: boolean
  onToggle: () => void
}

export function PreviewLineResult({ result, showRedacted, expanded, onToggle }: PreviewLineResultProps) {
  const isSuccess = result.error === null && result.parsed !== null
  const [rawExpanded, setRawExpanded] = useState(false)

  const multilineInfo = useMemo(() => {
    const lines = result.raw.split('\n')
    if (lines.length <= 1) return null
    return { firstLine: lines[0], extraCount: lines.length - 1 }
  }, [result.raw])

  const handleCopyError = useCallback(() => {
    if (result.error) {
      navigator.clipboard.writeText(result.error)
    }
  }, [result.error])

  return (
    <div className={cn(
      'rounded-md border text-sm overflow-hidden min-w-0',
      isSuccess ? 'border-border' : 'border-destructive/50',
    )}>
      <button
        type="button"
        className="flex w-full min-w-0 items-center gap-2 p-2 text-left hover:bg-muted/50"
        onClick={onToggle}
      >
        {expanded ? (
          <ChevronDown className="h-3 w-3 shrink-0" />
        ) : (
          <ChevronRight className="h-3 w-3 shrink-0" />
        )}
        <span className="text-xs text-muted-foreground shrink-0">L{result.lineNumber}</span>
        {isSuccess ? (
          <CheckCircle2 className="h-3.5 w-3.5 text-green-500 shrink-0" />
        ) : (
          <XCircle className="h-3.5 w-3.5 text-destructive shrink-0" />
        )}
        <span className="truncate font-mono text-xs flex-1">
          {multilineInfo ? multilineInfo.firstLine : result.raw}
        </span>
        {multilineInfo && (
          <Badge variant="secondary" className="text-[10px] shrink-0">
            +{multilineInfo.extraCount} {multilineInfo.extraCount === 1 ? 'line' : 'lines'}
          </Badge>
        )}
        {result.timestamp && (
          <Badge variant={result.timestampValid ? 'outline' : 'destructive'} className="text-[10px] shrink-0">
            <Clock className="h-2.5 w-2.5" />
            {result.timestampValid ? 'OK' : 'Invalid'}
          </Badge>
        )}
      </button>

      {expanded && (
        <div className="border-t p-2 space-y-2">
          {result.error ? (
            <div className="border-l-4 border-destructive rounded-r-md bg-destructive/5 p-3">
              <div className="flex items-center gap-2 mb-2">
                <AlertTriangle className="h-3.5 w-3.5 text-destructive shrink-0" />
                <span className="text-xs font-medium text-destructive">Parse Error</span>
                {result.error.length > 200 && (
                  <Button
                    variant="ghost"
                    size="icon"
                    className="h-5 w-5 ml-auto"
                    onClick={handleCopyError}
                    title="Copy error"
                  >
                    <Copy className="h-3 w-3" />
                  </Button>
                )}
              </div>
              <pre className="text-xs font-mono text-destructive/80 overflow-y-auto max-h-32 whitespace-pre-wrap break-words overflow-x-auto">
                {formatGrokError(result.error)}
              </pre>
            </div>
          ) : (
            <>
              {multilineInfo && (
                <div>
                  <button
                    type="button"
                    className="flex items-center gap-1 text-xs font-medium text-muted-foreground mb-1 hover:text-foreground transition-colors"
                    onClick={() => setRawExpanded((prev) => !prev)}
                  >
                    {rawExpanded ? (
                      <ChevronDown className="h-3 w-3" />
                    ) : (
                      <ChevronRight className="h-3 w-3" />
                    )}
                    Raw Input
                    <Badge variant="secondary" className="text-[10px] ml-1">
                      {multilineInfo.extraCount + 1} lines
                    </Badge>
                  </button>
                  {rawExpanded && (
                    <pre className="text-xs font-mono bg-muted rounded p-2 overflow-y-auto max-h-40 whitespace-pre-wrap break-words overflow-x-auto">
                      {result.raw}
                    </pre>
                  )}
                </div>
              )}
              <div>
                <p className="text-xs font-medium text-muted-foreground mb-1">Parsed</p>
                <pre className="text-xs font-mono bg-muted rounded p-2 overflow-y-auto max-h-60 whitespace-pre-wrap break-words overflow-x-auto">
                  {JSON.stringify(result.parsed, null, 2)}
                </pre>
              </div>
              {showRedacted && result.redacted && (
                <div>
                  <p className="text-xs font-medium text-muted-foreground mb-1">Redacted</p>
                  <pre className="text-xs font-mono bg-muted rounded p-2 overflow-y-auto max-h-60 whitespace-pre-wrap break-words overflow-x-auto">
                    {JSON.stringify(result.redacted, null, 2)}
                  </pre>
                </div>
              )}
              {result.timestamp && (
                <div className="flex items-center gap-2 text-xs">
                  <span className="text-muted-foreground">Timestamp:</span>
                  <code className="font-mono">{result.timestamp}</code>
                  {!result.timestampValid && (
                    <span className="text-destructive">Failed to parse</span>
                  )}
                </div>
              )}
            </>
          )}
        </div>
      )}
    </div>
  )
}
