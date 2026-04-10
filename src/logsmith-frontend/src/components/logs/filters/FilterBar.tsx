import { Button } from '@/components/ui/button'
import { FilterPill } from './FilterPill'
import type { FieldFilter } from '@/types'

interface FilterBarProps {
  filters: FieldFilter[]
  onToggle: (id: string) => void
  onNegate: (id: string) => void
  onRemove: (id: string) => void
  onClearAll: () => void
}

export function FilterBar({ filters, onToggle, onNegate, onRemove, onClearAll }: FilterBarProps) {
  if (filters.length === 0) return null

  return (
    <div className="flex flex-wrap gap-1 px-3 py-1.5 border-b border-border shrink-0">
      {filters.map((f) => (
        <FilterPill
          key={f.id}
          filter={f}
          onToggle={onToggle}
          onNegate={onNegate}
          onRemove={onRemove}
        />
      ))}
      <Button variant="ghost" size="sm" className="h-6 text-xs" onClick={onClearAll}>
        Clear all
      </Button>
    </div>
  )
}
