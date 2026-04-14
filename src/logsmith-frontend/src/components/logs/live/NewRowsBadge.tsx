import { ArrowUp } from 'lucide-react'
import { Button } from '@/components/ui/button'

interface NewRowsBadgeProps {
  pendingCount: number
  frozen: boolean
  onClick: () => void
}

export function NewRowsBadge({ pendingCount, frozen, onClick }: NewRowsBadgeProps) {
  if (!frozen || pendingCount <= 0) return null

  return (
    <div className="absolute top-2 left-1/2 -translate-x-1/2 z-20 pointer-events-none">
      <Button
        onClick={onClick}
        size="sm"
        className="pointer-events-auto h-7 gap-1.5 text-xs shadow-lg bg-primary/95 hover:bg-primary"
      >
        <ArrowUp className="h-3 w-3" />
        {pendingCount} new - jump to latest
      </Button>
    </div>
  )
}
