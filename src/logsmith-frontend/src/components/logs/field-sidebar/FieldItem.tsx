import { useState, useEffect, useRef } from 'react'
import { Plus } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible'
import { Skeleton } from '@/components/ui/skeleton'
import { searchService } from '@/lib/api/services/search.service'
import type { FieldInfo, AggregationRequest } from '@/types'

interface FieldItemProps {
  field: FieldInfo
  aggregationRequest: AggregationRequest
  onAddFilter: (field: string, value: string) => void
}

const TYPE_LABELS: Record<string, string> = {
  keyword: 'kw',
  text: 'txt',
  long: 'num',
  double: 'num',
  date: 'date',
  object: 'obj',
  nested: 'nest',
}

export function FieldItem({ field, aggregationRequest, onAddFilter }: FieldItemProps) {
  const [open, setOpen] = useState(false)
  const [values, setValues] = useState<Array<{ value: string; count: number }>>([])
  const [loading, setLoading] = useState(false)
  const abortRef = useRef<AbortController | null>(null)
  const requestKey = JSON.stringify(aggregationRequest)

  useEffect(() => {
    if (!open) {
      abortRef.current?.abort()
      return
    }

    abortRef.current?.abort()
    const controller = new AbortController()
    abortRef.current = controller
    setLoading(true)

    searchService.getTopValues(aggregationRequest, field.name, 5, controller.signal)
      .then((res) => {
        if (!controller.signal.aborted) {
          setValues(res.values)
          setLoading(false)
        }
      })
      .catch(() => {
        if (!controller.signal.aborted) {
          setValues([])
          setLoading(false)
        }
      })

    return () => controller.abort()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, requestKey, field.name])

  return (
    <Collapsible open={open} onOpenChange={setOpen}>
      <CollapsibleTrigger className="flex items-center gap-1 w-full text-left px-1 py-1 rounded hover:bg-muted text-sm">
        <span className="truncate flex-1">{field.name}</span>
        <span className="text-xs text-muted-foreground shrink-0">
          {TYPE_LABELS[field.type] ?? field.type}
        </span>
      </CollapsibleTrigger>
      <CollapsibleContent>
        <div className="pl-2 pb-1">
          {loading ? (
            <div className="space-y-1 py-1">
              {Array.from({ length: 3 }).map((_, i) => (
                <Skeleton key={i} className="h-4 w-full" />
              ))}
            </div>
          ) : values.length === 0 ? (
            <p className="text-xs text-muted-foreground py-1">No values</p>
          ) : (
            values.map((v) => (
              <div key={v.value} className="flex items-center gap-1 py-0.5 text-xs">
                <span className="truncate flex-1 font-mono">{v.value}</span>
                <span className="text-muted-foreground shrink-0">{v.count}</span>
                <Button
                  variant="ghost"
                  size="sm"
                  className="h-5 w-5 p-0 shrink-0"
                  onClick={() => onAddFilter(field.name, v.value)}
                  title={`Filter by ${field.name}:${v.value}`}
                >
                  <Plus className="h-3 w-3" />
                </Button>
              </div>
            ))
          )}
        </div>
      </CollapsibleContent>
    </Collapsible>
  )
}
