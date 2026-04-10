import { Search } from 'lucide-react'
import { QueryInput } from './QueryInput'
import type { FieldInfo, AggregationRequest } from '@/types'

interface SearchBarProps {
  query: string
  onQueryChange: (query: string) => void
  onSubmit: () => void
  fields: FieldInfo[]
  aggregationRequest: AggregationRequest
}

export function SearchBar({ query, onQueryChange, onSubmit, fields, aggregationRequest }: SearchBarProps) {
  return (
    <div className="flex items-center gap-2 flex-1">
      <Search className="h-4 w-4 text-muted-foreground shrink-0" />
      <QueryInput
        value={query}
        onChange={onQueryChange}
        onSubmit={onSubmit}
        fields={fields}
        aggregationRequest={aggregationRequest}
      />
    </div>
  )
}
