import { useEffect, useRef } from 'react'
import { SuggestionItem } from './SuggestionItem'
import type { Suggestion } from '@/types'

interface SuggestionDropdownProps {
  suggestions: Suggestion[]
  highlightedIndex: number
  onSelect: (suggestion: Suggestion) => void
  visible: boolean
}

export function SuggestionDropdown({ suggestions, highlightedIndex, onSelect, visible }: SuggestionDropdownProps) {
  const listRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (highlightedIndex >= 0 && listRef.current) {
      const item = listRef.current.children[highlightedIndex] as HTMLElement | undefined
      item?.scrollIntoView({ block: 'nearest' })
    }
  }, [highlightedIndex])

  if (!visible || suggestions.length === 0) return null

  return (
    <div
      ref={listRef}
      className="absolute top-full left-0 right-0 z-50 bg-popover border border-border rounded-md shadow-md max-h-48 overflow-auto mt-1"
    >
      {suggestions.map((s, i) => (
        <SuggestionItem
          key={`${s.type}-${s.label}`}
          suggestion={s}
          isHighlighted={i === highlightedIndex}
          onClick={() => onSelect(s)}
        />
      ))}
    </div>
  )
}
