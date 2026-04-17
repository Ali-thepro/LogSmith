import { useState, useRef, useCallback, useEffect } from 'react'
import { Input } from '@/components/ui/input'
import { SuggestionDropdown } from './SuggestionDropdown'
import { getQueryContext } from './query-context'
import { searchService } from '@/lib/api/services/search.service'
import { useDebounce } from '@/hooks/useDebounce'
import type { FieldInfo, Suggestion, AggregationRequest } from '@/types'

interface QueryInputProps {
  value: string
  onChange: (value: string) => void
  onSubmit: () => void
  fields: FieldInfo[]
  aggregationRequest: AggregationRequest
}

export function QueryInput({ value, onChange, onSubmit, fields, aggregationRequest }: QueryInputProps) {
  const [suggestions, setSuggestions] = useState<Suggestion[]>([])
  const [highlightedIndex, setHighlightedIndex] = useState(-1)
  const [showDropdown, setShowDropdown] = useState(false)
  const [valueContext, setValueContext] = useState<{ fieldName: string; partial: string } | null>(null)
  const inputRef = useRef<HTMLInputElement>(null)
  const abortRef = useRef<AbortController | null>(null)
  const contextRef = useRef<ReturnType<typeof getQueryContext> | null>(null)

  const debouncedValueContext = useDebounce(valueContext, 300)

  const updateSuggestions = useCallback((query: string, cursorPos: number) => {
    const ctx = getQueryContext(query, cursorPos)
    contextRef.current = ctx

    if (ctx.type === 'field') {
      const filtered = fields
        .filter((f) => f.searchable && f.name.toLowerCase().includes(ctx.partial.toLowerCase()))
        .slice(0, 15)
        .map((f): Suggestion => ({
          type: 'field',
          label: f.name,
          detail: `(${f.type})`,
          insertText: `${f.name}:`,
        }))
      setSuggestions(filtered)
      setHighlightedIndex(-1)
      setShowDropdown(filtered.length > 0)
      setValueContext(null)
    } else if (ctx.type === 'value' && ctx.fieldName) {
      setHighlightedIndex(-1)
      setValueContext({ fieldName: ctx.fieldName, partial: ctx.partial })
      setShowDropdown(true)
    } else {
      setSuggestions([])
      setHighlightedIndex(-1)
      setShowDropdown(false)
      setValueContext(null)
    }
  }, [fields])

  useEffect(() => {
    if (!debouncedValueContext?.fieldName) return

    abortRef.current?.abort()
    const controller = new AbortController()
    abortRef.current = controller

    searchService.getTopValues(aggregationRequest, debouncedValueContext.fieldName, 10, controller.signal)
      .then((res) => {
        const filtered = res.values
          .filter((v) => v.value.toLowerCase().includes((debouncedValueContext.partial ?? '').toLowerCase()))
          .map((v): Suggestion => ({
            type: 'value',
            label: v.value,
            detail: `(${v.count})`,
            insertText: v.value.includes(' ') ? `"${v.value}"` : v.value,
          }))
        setSuggestions(filtered)
        setHighlightedIndex(-1)
        setShowDropdown(filtered.length > 0)
      })
      .catch(() => {})

    return () => controller.abort()
  }, [debouncedValueContext, aggregationRequest])

  const handleSelect = useCallback((suggestion: Suggestion) => {
    const ctx = contextRef.current
    if (!ctx) return

    const before = value.slice(0, ctx.replaceStart)
    const after = value.slice(ctx.replaceEnd)
    const newValue = before + suggestion.insertText + (suggestion.type === 'field' ? '' : ' ') + after
    const newCursor = ctx.replaceStart + suggestion.insertText.length + (suggestion.type === 'field' ? 0 : 1)

    onChange(newValue)

    if (suggestion.type === 'field') {
      setSuggestions([])
      setHighlightedIndex(-1)
    } else {
      setShowDropdown(false)
      setSuggestions([])
      setHighlightedIndex(-1)
    }

    requestAnimationFrame(() => {
      inputRef.current?.setSelectionRange(newCursor, newCursor)
      inputRef.current?.focus()

      if (suggestion.type === 'field') {
        updateSuggestions(newValue, newCursor)
      }
    })
  }, [value, onChange, updateSuggestions])

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (!showDropdown || suggestions.length === 0) {
      if (e.key === 'Enter') {
        e.preventDefault()
        onSubmit()
      }
      return
    }

    switch (e.key) {
      case 'ArrowDown':
        e.preventDefault()
        setHighlightedIndex((prev) => (prev < 0 ? 0 : (prev + 1) % suggestions.length))
        break
      case 'ArrowUp':
        e.preventDefault()
        setHighlightedIndex((prev) => (prev < 0 ? suggestions.length - 1 : (prev - 1 + suggestions.length) % suggestions.length))
        break
      case 'Enter':
        e.preventDefault()
        if (highlightedIndex >= 0 && highlightedIndex < suggestions.length) {
          handleSelect(suggestions[highlightedIndex])
        } else {
          onSubmit()
        }
        break
      case 'Escape':
        e.preventDefault()
        setShowDropdown(false)
        break
    }
  }

  return (
    <div className="relative flex-1">
      <Input
        ref={inputRef}
        value={value}
        onChange={(e) => {
          onChange(e.target.value)
          const cursorPos = e.target.selectionStart ?? e.target.value.length
          updateSuggestions(e.target.value, cursorPos)
        }}
        onKeyDown={handleKeyDown}
        onBlur={() => {
          setTimeout(() => setShowDropdown(false), 150)
        }}
        onFocus={() => {
          if (value.trim()) {
            const cursorPos = inputRef.current?.selectionStart ?? value.length
            updateSuggestions(value, cursorPos)
          }
        }}
        placeholder="Search logs... (Lucene syntax)"
        className="h-8 text-sm font-mono"
      />
      <SuggestionDropdown
        suggestions={suggestions}
        highlightedIndex={highlightedIndex}
        onSelect={handleSelect}
        visible={showDropdown}
      />
    </div>
  )
}
