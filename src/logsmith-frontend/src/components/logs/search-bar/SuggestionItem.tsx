import { Hash, Code, Type } from 'lucide-react'
import { cn } from '@/lib/utils'
import type { Suggestion } from '@/types'

interface SuggestionItemProps {
  suggestion: Suggestion
  isHighlighted: boolean
  onClick: () => void
}

const ICONS = {
  field: Hash,
  operator: Code,
  value: Type,
}

export function SuggestionItem({ suggestion, isHighlighted, onClick }: SuggestionItemProps) {
  const Icon = ICONS[suggestion.type]

  return (
    <div
      className={cn(
        'flex items-center gap-2 cursor-pointer px-2 py-1.5 text-sm',
        isHighlighted && 'bg-accent text-accent-foreground'
      )}
      onClick={onClick}
      onMouseDown={(e) => e.preventDefault()}
    >
      <Icon className="h-3.5 w-3.5 shrink-0 text-muted-foreground" />
      <span>{suggestion.label}</span>
      {suggestion.detail && (
        <span className="text-muted-foreground text-xs ml-auto">{suggestion.detail}</span>
      )}
    </div>
  )
}
