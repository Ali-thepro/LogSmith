import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { cn } from '@/lib/utils'
import type { RetrievalJob, RetrievalJobStatus } from '@/types'

interface JobListProps {
  jobs: RetrievalJob[]
  selectedJobId: string | null
  loading: boolean
  error: string | null
  polling: boolean
  onSelect: (jobId: string) => void
  onRefresh: () => void
}

function formatDate(value: string): string {
  return new Date(value).toLocaleString()
}

function statusTone(status: RetrievalJobStatus): string {
  if (status === 'COMPLETED') return 'bg-emerald-100 text-emerald-700'
  if (status === 'RUNNING' || status === 'QUEUED' || status === 'CANCELLING') return 'bg-blue-100 text-blue-700'
  if (status === 'FAILED' || status === 'DELETE_FAILED') return 'bg-red-100 text-red-700'
  return 'bg-muted text-muted-foreground'
}

export function JobList({
  jobs,
  selectedJobId,
  loading,
  error,
  polling,
  onSelect,
  onRefresh,
}: JobListProps) {
  return (
    <div className="h-full flex flex-col border-r border-border min-w-0">
      <div className="px-3 py-2 border-b border-border flex items-center justify-between gap-2">
        <div>
          <p className="text-sm font-medium">Retrieval Jobs</p>
          <p className="text-xs text-muted-foreground">{jobs.length} total</p>
        </div>
        <Button variant="outline" size="sm" onClick={onRefresh}>Refresh</Button>
      </div>
      {polling && (
        <div className="px-3 py-1 text-xs text-muted-foreground border-b border-border">
          Polling active jobs...
        </div>
      )}
      <div className="flex-1 overflow-auto p-2 space-y-2">
        {loading && (
          <>
            <Skeleton className="h-20 w-full" />
            <Skeleton className="h-20 w-full" />
            <Skeleton className="h-20 w-full" />
          </>
        )}
        {!loading && error && (
          <p className="text-sm text-destructive px-2 py-1">{error}</p>
        )}
        {!loading && !error && jobs.length === 0 && (
          <p className="text-sm text-muted-foreground px-2 py-1">No retrieval jobs found.</p>
        )}
        {!loading && !error && jobs.map((job) => (
          <button
            key={job.jobId}
            type="button"
            onClick={() => onSelect(job.jobId)}
            className={cn(
              'w-full text-left rounded-lg border p-3 space-y-2 hover:bg-accent/30',
              selectedJobId === job.jobId && 'border-primary bg-accent/30'
            )}
          >
            <div className="flex items-center justify-between gap-2">
              <p className="text-sm font-medium truncate">{job.serviceName}</p>
              <Badge className={cn('uppercase', statusTone(job.status))} variant="secondary">
                {job.status}
              </Badge>
            </div>
            <p className="text-xs text-muted-foreground">{job.jobId.slice(0, 8)}...</p>
            <p className="text-xs text-muted-foreground">
              {formatDate(job.from)} {'->'} {formatDate(job.to)}
            </p>
          </button>
        ))}
      </div>
    </div>
  )
}
