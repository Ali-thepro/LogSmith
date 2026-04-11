import { Badge } from '@/components/ui/badge'
import { X, MinusCircle } from 'lucide-react'
import { cn } from '@/lib/utils'
import type { FieldFilter } from '@/types'

interface FilterPillProps {
  filter: FieldFilter
  onToggle: (id: string) => void
  onNegate: (id: string) => void
  onRemove: (id: string) => void
}

export function FilterPill({ filter, onToggle, onNegate, onRemove }: FilterPillProps) {
  return (
    <Badge
      variant="outline"
      className={cn(
        'gap-1 cursor-pointer select-none pr-1',
        !filter.enabled && 'opacity-40'
      )}
      onClick={() => onToggle(filter.id)}
    >
      {filter.negated && <span className="text-destructive font-semibold">NOT</span>}
      <span className="text-muted-foreground">{filter.field}</span>
      <span className="text-muted-foreground">:</span>
      <span>{filter.value}</span>
      <button
        type="button"
        className="ml-0.5 rounded-full p-0.5 hover:bg-muted"
        onClick={(e) => {
          e.stopPropagation()
          onNegate(filter.id)
        }}
        title="Toggle NOT"
      >
        <MinusCircle className="h-3 w-3" />
      </button>
      <button
        type="button"
        className="rounded-full p-0.5 hover:bg-muted"
        onClick={(e) => {
          e.stopPropagation()
          onRemove(filter.id)
        }}
        title="Remove filter"
      >
        <X className="h-3 w-3" />
      </button>
    </Badge>
  )
}
