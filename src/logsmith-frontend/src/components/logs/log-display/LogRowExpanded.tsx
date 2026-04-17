import { useState } from 'react'
import { ChevronUp, Plus, Copy } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible'
import { LogLevelBadge } from './LogLevelBadge'
import { toast } from 'sonner'
import type { LogEntry } from '@/types'

interface LogRowExpandedProps {
  entry: LogEntry
  onAddFilter: (field: string, value: string) => void
  onClose: () => void
}

function copyToClipboard(text: string) {
  navigator.clipboard.writeText(text)
  toast.success('Copied to clipboard')
}

export function LogRowExpanded({ entry, onAddFilter, onClose }: LogRowExpandedProps) {
  const [rawOpen, setRawOpen] = useState(false)

  const metaFields: [string, string][] = [
    ['timestamp', entry.timestamp ?? ''],
    ...(entry.level ? ([['level', entry.level]] as [string, string][]) : []),
    ...(entry.message ? ([['message', entry.message]] as [string, string][]) : []),
  ]

  const dynamicFields = Object.entries(entry.fields).filter(
    ([key]) => !['@timestamp', 'level', 'message', 'raw'].includes(key)
  )

  return (
    <div className="bg-primary/5 border-l-4 border-l-primary border-b border-border p-3 text-xs">
      <div className="flex justify-between items-start mb-2">
        <span className="text-muted-foreground">ID: {entry.id}</span>
        <Button variant="ghost" size="sm" className="h-6 w-6 p-0" onClick={onClose}>
          <ChevronUp className="h-3.5 w-3.5" />
        </Button>
      </div>

      <table className="w-full">
        <tbody>
          {metaFields.map(([key, val]) => (
            <tr key={key} className="border-b border-border/50">
              <td className="py-1 pr-3 text-muted-foreground font-mono align-top w-[140px]">{key}</td>
              <td className="py-1 font-mono">
                <div className="flex items-center gap-1">
                  {key === 'message' ? (
                    <pre className="whitespace-pre-wrap break-words font-mono text-xs">{val}</pre>
                  ) : key === 'level' ? (
                    <LogLevelBadge level={val || null} />
                  ) : (
                    <span className="break-all">{val}</span>
                  )}
                </div>
              </td>
            </tr>
          ))}
          {dynamicFields.map(([key, val]) => (
            <tr key={key} className="border-b border-border/50">
              <td className="py-1 pr-3 text-muted-foreground font-mono align-top w-[140px]">{key}</td>
              <td className="py-1 font-mono">
                <div className="flex items-center gap-1">
                  <span className="break-all">{String(val)}</span>
                  <Button
                    variant="ghost"
                    size="sm"
                    className="h-5 w-5 p-0 shrink-0"
                    onClick={() => onAddFilter(key, String(val))}
                    title="Add as filter"
                  >
                    <Plus className="h-3 w-3" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    className="h-5 w-5 p-0 shrink-0"
                    onClick={() => copyToClipboard(String(val))}
                    title="Copy value"
                  >
                    <Copy className="h-3 w-3" />
                  </Button>
                </div>
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      {entry.raw && (
        <Collapsible open={rawOpen} onOpenChange={setRawOpen} className="mt-2">
          <CollapsibleTrigger asChild>
            <Button variant="ghost" size="sm" className="h-6 text-xs">
              {rawOpen ? 'Hide' : 'Show'} raw log
            </Button>
          </CollapsibleTrigger>
          <CollapsibleContent>
            <pre className="text-xs font-mono bg-muted p-2 rounded overflow-x-auto max-h-48 mt-1">
              {entry.raw}
            </pre>
          </CollapsibleContent>
        </Collapsible>
      )}
    </div>
  )
}
