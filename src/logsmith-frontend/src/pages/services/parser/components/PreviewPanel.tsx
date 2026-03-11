import { useState, useRef, useEffect, useCallback } from 'react'
import { Loader2, CheckCircle2, XCircle, ChevronsDownUp, ChevronsUpDown, AlertTriangle } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { PreviewLineResult } from './PreviewLineResult'
import { formatGrokError } from '@/pages/services/parser/utils/formatGrokError'
import type { PreviewParserProfileResponse } from '@/types'

interface PreviewPanelProps {
  preview: PreviewParserProfileResponse | null
  loading: boolean
  error: string | null
  hasRedaction: boolean
}

export function PreviewPanel({ preview, loading, error, hasRedaction }: PreviewPanelProps) {
  const [expandedLines, setExpandedLines] = useState<Set<number>>(new Set())
  const [allExpanded, setAllExpanded] = useState(true)

  // Initialize expanded state when new results arrive
  const resultCount = preview?.results?.length ?? 0
  const prevResultCountRef = useRef(0)

  useEffect(() => {
    if (resultCount > 0 && resultCount !== prevResultCountRef.current && allExpanded && preview) {
      prevResultCountRef.current = resultCount
      const id = setTimeout(() => {
        setExpandedLines(new Set(preview.results.map((r) => r.lineNumber)))
      }, 0)
      return () => clearTimeout(id)
    }
  }, [resultCount, allExpanded, preview])

  const handleToggleLine = useCallback((lineNumber: number) => {
    setExpandedLines((prev) => {
      const next = new Set(prev)
      if (next.has(lineNumber)) {
        next.delete(lineNumber)
      } else {
        next.add(lineNumber)
      }
      return next
    })
  }, [])

  const handleToggleAll = useCallback(() => {
    if (!preview?.results) return
    setAllExpanded((prev) => {
      const next = !prev
      if (next) {
        setExpandedLines(new Set(preview.results.map((r) => r.lineNumber)))
      } else {
        setExpandedLines(new Set())
      }
      return next
    })
  }, [preview])

  // Show full spinner only on first load (no existing results)
  if (loading && !preview) {
    return (
      <div className="flex flex-col items-center justify-center h-full py-12 text-muted-foreground">
        <Loader2 className="h-6 w-6 animate-spin mb-2" />
        <p className="text-sm">Running preview...</p>
      </div>
    )
  }

  if (error && !preview) {
    return (
      <div className="flex flex-col items-center justify-center h-full p-4">
        <div className="w-full rounded-md border border-destructive/50 bg-destructive/5 p-4">
          <div className="flex items-center gap-2 mb-2">
            <XCircle className="h-4 w-4 text-destructive shrink-0" />
            <span className="text-sm font-medium text-destructive">Preview Error</span>
          </div>
          <pre className="text-xs font-mono text-destructive/80 overflow-y-auto max-h-32 whitespace-pre-wrap break-all">
            {formatGrokError(error)}
          </pre>
        </div>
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
        {loading && (
          <Loader2 className="h-3.5 w-3.5 animate-spin text-muted-foreground" />
        )}
        <div className="ml-auto flex items-center gap-2">
          <span className="text-xs text-muted-foreground">
            {results.length} {results.length === 1 ? 'line' : 'lines'}
          </span>
          <Button
            variant="ghost"
            size="icon"
            className="h-6 w-6"
            onClick={handleToggleAll}
            title={allExpanded ? 'Collapse all' : 'Expand all'}
          >
            {allExpanded ? (
              <ChevronsDownUp className="h-3.5 w-3.5" />
            ) : (
              <ChevronsUpDown className="h-3.5 w-3.5" />
            )}
          </Button>
        </div>
      </div>

      {/* Error banner — shown when stale results are visible but the latest preview failed */}
      {error && (
        <div className="mx-3 mt-3 rounded-md border border-destructive/50 bg-destructive/5 p-3">
          <div className="flex items-center gap-2 mb-1">
            <AlertTriangle className="h-3.5 w-3.5 text-destructive shrink-0" />
            <span className="text-xs font-medium text-destructive">Preview failed  showing last results</span>
          </div>
          <p className="text-xs font-mono text-destructive/80 break-words whitespace-pre-wrap">
            {formatGrokError(error)}
          </p>
        </div>
      )}

      {/* Results list */}
      <div className="flex-1 min-h-0 overflow-y-auto overflow-x-hidden">
        <div className={`p-3 space-y-2 min-w-0 ${loading ? 'opacity-60 transition-opacity' : ''}`}>
          {results.map((result) => (
            <PreviewLineResult
              key={result.lineNumber}
              result={result}
              showRedacted={hasRedaction}
              expanded={expandedLines.has(result.lineNumber)}
              onToggle={() => handleToggleLine(result.lineNumber)}
            />
          ))}
        </div>
      </div>


    </div>
  )
}
