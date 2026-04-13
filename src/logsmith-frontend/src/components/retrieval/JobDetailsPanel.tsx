import { ExternalLink } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils'
import type { RetrievalJob, RetrievalJobStatus } from '@/types'

interface JobDetailsPanelProps {
  job: RetrievalJob | null
  onOpenLogs: (job: RetrievalJob) => void
}

function statusTone(status: RetrievalJobStatus): string {
  if (status === 'COMPLETED') return 'bg-emerald-100 text-emerald-700'
  if (status === 'RUNNING' || status === 'QUEUED' || status === 'CANCELLING') return 'bg-blue-100 text-blue-700'
  if (status === 'FAILED' || status === 'DELETE_FAILED') return 'bg-red-100 text-red-700'
  return 'bg-muted text-muted-foreground'
}

function formatDate(value: string): string {
  return new Date(value).toLocaleString()
}

export function JobDetailsPanel({ job, onOpenLogs }: JobDetailsPanelProps) {
  if (!job) {
    return (
      <div className="h-full flex items-center justify-center text-sm text-muted-foreground">
        Select a retrieval job to inspect details.
      </div>
    )
  }

  return (
    <div className="h-full overflow-auto p-4 space-y-4">
      <Card className="gap-4">
        <CardHeader>
          <CardTitle className="flex items-center justify-between gap-2">
            <span>{job.serviceName}</span>
            <Badge className={cn('uppercase', statusTone(job.status))} variant="secondary">
              {job.status}
            </Badge>
          </CardTitle>
          <CardDescription>{job.jobId}</CardDescription>
        </CardHeader>
        <CardContent className="space-y-2 text-sm">
          <p><span className="text-muted-foreground">Window:</span> {formatDate(job.from)} {'->'} {formatDate(job.to)}</p>
          <p><span className="text-muted-foreground">Created:</span> {formatDate(job.createdAt)}</p>
          <p><span className="text-muted-foreground">Expires:</span> {formatDate(job.expiresAt)}</p>
          <p><span className="text-muted-foreground">TTL:</span> {job.ttlHours}h</p>
          <p><span className="text-muted-foreground">Truncated:</span> {job.truncated ? 'Yes' : 'No'}</p>
          {job.errorMessage && (
            <p className="text-destructive"><span className="text-muted-foreground">Error:</span> {job.errorMessage}</p>
          )}
        </CardContent>
      </Card>

      <Card className="gap-4">
        <CardHeader>
          <CardTitle>Progress</CardTitle>
        </CardHeader>
        <CardContent className="space-y-2 text-sm">
          <p><span className="text-muted-foreground">Scanned:</span> {job.progress.recordsScanned.toLocaleString()}</p>
          <p><span className="text-muted-foreground">Matched:</span> {job.progress.recordsMatched.toLocaleString()}</p>
          <p><span className="text-muted-foreground">Indexed:</span> {job.progress.recordsIndexed.toLocaleString()}</p>
          <Button
            onClick={() => onOpenLogs(job)}
            className="mt-2"
            disabled={job.status !== 'COMPLETED'}
          >
            <ExternalLink className="h-4 w-4 mr-1" />
            Open Restored Logs
          </Button>
        </CardContent>
      </Card>
    </div>
  )
}
