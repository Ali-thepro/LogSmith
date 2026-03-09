import { Loader2, CheckCircle2, XCircle } from 'lucide-react'
import { ScrollArea } from '@/components/ui/scroll-area'
import { PreviewLineResult } from './PreviewLineResult'
import type { PreviewParserProfileResponse } from '@/types'

interface PreviewPanelProps {
  preview: PreviewParserProfileResponse | null
  loading: boolean
  error: string | null
  hasRedaction: boolean
}

export function PreviewPanel({ preview, loading, error, hasRedaction }: PreviewPanelProps) {
  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center h-full py-12 text-muted-foreground">
        <Loader2 className="h-6 w-6 animate-spin mb-2" />
        <p className="text-sm">Running preview...</p>
      </div>
    )
  }

  if (error) {
    return (
      <div className="flex flex-col items-center justify-center h-full py-12">
        <XCircle className="h-6 w-6 text-destructive mb-2" />
        <p className="text-sm text-destructive">{error}</p>
      </div>
    )
  }

  if (!preview) {
    return (
      <div className="flex flex-col items-center justify-center h-full py-12 text-muted-foreground">
        <p className="text-sm text-center">
          Paste sample logs and configure a parser to see preview results.
        </p>
      </div>
    )
  }

  const { results, successCount, failureCount } = preview

  return (
    <div className="flex flex-col h-full min-h-0">
      {/* Summary bar */}
      <div className="flex items-center gap-3 p-3 border-b text-sm">
        <div className="flex items-center gap-1.5 text-green-600 dark:text-green-400">
          <CheckCircle2 className="h-4 w-4" />
          <span className="font-medium">{successCount}</span>
          <span className="text-muted-foreground">parsed</span>
        </div>
        {failureCount > 0 && (
          <div className="flex items-center gap-1.5 text-destructive">
            <XCircle className="h-4 w-4" />
            <span className="font-medium">{failureCount}</span>
            <span className="text-muted-foreground">{failureCount === 1 ? 'error' : 'errors'}</span>
          </div>
        )}
        <div className="ml-auto text-xs text-muted-foreground">
          {results.length} {results.length === 1 ? 'line' : 'lines'}
        </div>
      </div>

      {/* Results list */}
      <ScrollArea className="flex-1">
        <div className="p-3 space-y-2">
          {results.map((result) => (
            <PreviewLineResult
              key={result.lineNumber}
              result={result}
              showRedacted={hasRedaction}
            />
          ))}
        </div>
      </ScrollArea>
    </div>
  )
}
