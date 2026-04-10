import { useState } from 'react'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { FieldItem } from './FieldItem'
import type { FieldInfo, AggregationRequest } from '@/types'

interface FieldSidebarProps {
  fields: FieldInfo[]
  loading: boolean
  error?: string | null
  aggregationRequest: AggregationRequest
  onAddFilter: (field: string, value: string) => void
}

export function FieldSidebar({ fields, loading, error, aggregationRequest, onAddFilter }: FieldSidebarProps) {
  const [search, setSearch] = useState('')

  // Filter out non-aggregatable fields and internal fields
  const HIDDEN_FIELDS = new Set(['raw', 'message', 'tenant_id', '@timestamp', 'ingested_at', 'timestamp'])
  const NON_AGGREGATABLE_TYPES = new Set(['text', 'date'])
  const aggregatable = fields.filter((f) => !NON_AGGREGATABLE_TYPES.has(f.type) && !HIDDEN_FIELDS.has(f.name))

  const filtered = search
    ? aggregatable.filter((f) => f.name.toLowerCase().includes(search.toLowerCase()))
    : aggregatable

  return (
    <div className="h-full overflow-y-auto p-2 flex flex-col">
      <Input
        placeholder="Filter fields..."
        value={search}
        onChange={(e) => setSearch(e.target.value)}
        className="h-7 text-xs mb-2 shrink-0"
      />
      {error && (
        <p className="text-xs text-destructive py-2">Failed to load fields</p>
      )}
      {loading && fields.length === 0 ? (
        <div className="space-y-2">
          {Array.from({ length: 8 }).map((_, i) => (
            <Skeleton key={i} className="h-6 w-full" />
          ))}
        </div>
      ) : (
        <div className="flex-1 min-h-0">
          {filtered.map((f) => (
            <FieldItem
              key={f.name}
              field={f}
              aggregationRequest={aggregationRequest}
              onAddFilter={onAddFilter}
            />
          ))}
          {filtered.length === 0 && (
            <p className="text-xs text-muted-foreground py-2">No fields found</p>
          )}
        </div>
      )}
    </div>
  )
}
