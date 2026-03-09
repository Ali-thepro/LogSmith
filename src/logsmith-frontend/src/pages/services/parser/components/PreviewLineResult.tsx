import { useState } from 'react'
import { ChevronDown, ChevronRight, CheckCircle2, XCircle, Clock } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils'
import type { ParsedLogPreview } from '@/types'

interface PreviewLineResultProps {
  result: ParsedLogPreview
  showRedacted: boolean
}

export function PreviewLineResult({ result, showRedacted }: PreviewLineResultProps) {
  const [expanded, setExpanded] = useState(result.error !== null)

  const isSuccess = result.error === null && result.parsed !== null

  return (
    <div className={cn(
      'rounded-md border text-sm',
      isSuccess ? 'border-border' : 'border-destructive/50',
    )}>
      <button
        type="button"
        className="flex w-full items-center gap-2 p-2 text-left hover:bg-muted/50 transition-colors"
        onClick={() => setExpanded(!expanded)}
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
        <span className="truncate font-mono text-xs flex-1">{result.raw}</span>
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
            <div className="text-xs text-destructive bg-destructive/10 rounded p-2 font-mono">
              {result.error}
            </div>
          ) : (
            <>
              <div>
                <p className="text-xs font-medium text-muted-foreground mb-1">Parsed</p>
                <pre className="text-xs font-mono bg-muted rounded p-2 overflow-y-auto max-h-60 whitespace-pre-wrap break-all">
                  {JSON.stringify(result.parsed, null, 2)}
                </pre>
              </div>
              {showRedacted && result.redacted && (
                <div>
                  <p className="text-xs font-medium text-muted-foreground mb-1">Redacted</p>
                  <pre className="text-xs font-mono bg-muted rounded p-2 overflow-y-auto max-h-60 whitespace-pre-wrap break-all">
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
