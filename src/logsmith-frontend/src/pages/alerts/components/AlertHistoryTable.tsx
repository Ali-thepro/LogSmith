import { useState, useEffect } from 'react'
import { Clock } from 'lucide-react'
import { toast } from 'sonner'
import { alertService } from '@/lib/api/services/alert.service'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import type { AlertRuleFire, Page } from '@/types'

function formatDuration(seconds: number): string {
  if (seconds >= 3600) {
    const hours = seconds / 3600
    return hours === 1 ? '1 hour' : `${hours} hours`
  }
  const minutes = seconds / 60
  if (minutes === 1) return '1 minute'
  if (Number.isInteger(minutes)) return `${minutes} minutes`
  return `${seconds} seconds`
}

function statusVariant(status: string): 'default' | 'secondary' | 'destructive' | 'outline' {
  switch (status) {
    case 'SUCCESS': return 'default'
    case 'PARTIAL_FAILURE': return 'secondary'
    case 'FAILED': return 'destructive'
    default: return 'outline'
  }
}

interface AlertHistoryTableProps {
  ruleId: string
}

export function AlertHistoryTable({ ruleId }: AlertHistoryTableProps) {
  const [history, setHistory] = useState<Page<AlertRuleFire> | null>(null)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    /* eslint-disable react-hooks/set-state-in-effect*/
    let cancelled = false
    const run = async () => {
      setLoading(true)
      try {
        const data = await alertService.getHistory(ruleId, page, 10)
        if (!cancelled) setHistory(data)
      } catch {
        toast.error('Failed to load fire history')
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void run()
    /* eslint-enable react-hooks/set-state-in-effect */
    return () => {
      cancelled = true
    }
  }, [ruleId, page])

  if (loading) {
    return (
      <div className="space-y-3">
        {Array.from({ length: 3 }).map((_, i) => (
          <Skeleton key={i} className="h-10 w-full" />
        ))}
      </div>
    )
  }

  if (!history || history.empty) {
    return (
      <div className="flex flex-col items-center justify-center py-12 text-muted-foreground">
        <Clock className="h-10 w-10 mb-3" />
        <p>No alerts have fired yet</p>
      </div>
    )
  }

  return (
    <div className="space-y-4">
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Fired At</TableHead>
            <TableHead>Events Found</TableHead>
            <TableHead>Window</TableHead>
            <TableHead>Status</TableHead>
            <TableHead>Error</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {history.content.map((fire) => (
            <TableRow key={fire.id}>
              <TableCell>
                {new Date(fire.firedAt).toLocaleString()}
              </TableCell>
              <TableCell>{fire.evaluatedCount}</TableCell>
              <TableCell>{formatDuration(fire.windowSeconds)}</TableCell>
              <TableCell>
                <Badge variant={statusVariant(fire.notificationStatus)}>
                  {fire.notificationStatus}
                </Badge>
              </TableCell>
              <TableCell className="max-w-[200px] truncate">
                {fire.errorMessage || '\u2014'}
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <div className="flex items-center justify-between">
        <p className="text-sm text-muted-foreground">
          Page {history.number + 1} of {history.totalPages}
        </p>
        <div className="flex gap-2">
          <Button
            variant="outline"
            size="sm"
            disabled={history.first}
            onClick={() => setPage(p => p - 1)}
          >
            Previous
          </Button>
          <Button
            variant="outline"
            size="sm"
            disabled={history.last}
            onClick={() => setPage(p => p + 1)}
          >
            Next
          </Button>
        </div>
      </div>
    </div>
  )
}
