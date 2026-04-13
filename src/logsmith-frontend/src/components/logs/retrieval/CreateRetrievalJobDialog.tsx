import { useEffect, useMemo, useState } from 'react'
import { Loader2 } from 'lucide-react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { retrievalService } from '@/lib/api/services/retrieval.service'
import type { RetrievalJob } from '@/types'

interface CreateRetrievalJobDialogProps {
  serviceId?: string
  onCreated: (job: RetrievalJob) => void
  defaultFrom?: string
  defaultTo?: string
}

function toDatetimeLocal(iso: string): string {
  const d = new Date(iso)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function startOfTodayIso(): string {
  const now = new Date()
  const start = new Date(now.getFullYear(), now.getMonth(), now.getDate(), 0, 0, 0, 0)
  return start.toISOString()
}

export function CreateRetrievalJobDialog({
  serviceId,
  onCreated,
  defaultFrom,
  defaultTo,
}: CreateRetrievalJobDialogProps) {
  const [open, setOpen] = useState(false)
  const [loading, setLoading] = useState(false)
  const [from, setFrom] = useState(() => toDatetimeLocal(defaultFrom ?? startOfTodayIso()))
  const [to, setTo] = useState(() => toDatetimeLocal(defaultTo ?? new Date().toISOString()))
  const [ttlHours, setTtlHours] = useState('24')
  const [maxRecords, setMaxRecords] = useState('')

  useEffect(() => {
    if (!open) return
    setFrom(toDatetimeLocal(defaultFrom ?? startOfTodayIso()))
    setTo(toDatetimeLocal(defaultTo ?? new Date().toISOString()))
  }, [defaultFrom, defaultTo, open])

  const canSubmit = useMemo(() => {
    if (!serviceId || !from || !to) return false
    const fromIso = new Date(from).toISOString()
    const toIso = new Date(to).toISOString()
    return new Date(fromIso).getTime() < new Date(toIso).getTime()
  }, [from, serviceId, to])

  const handleCreate = async () => {
    if (!serviceId || !canSubmit) return
    setLoading(true)
    try {
      const job = await retrievalService.createJob({
        serviceId,
        from: new Date(from).toISOString(),
        to: new Date(to).toISOString(),
        ttlHours: Number(ttlHours),
        maxRecords: maxRecords ? Number(maxRecords) : undefined,
      })
      toast.success('Retrieval job created')
      onCreated(job)
      setOpen(false)
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Failed to create retrieval job'
      toast.error(message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <>
      <Button
        variant="outline"
        size="sm"
        className="shrink-0"
        disabled={!serviceId}
        onClick={() => setOpen(true)}
        title={serviceId ? 'Create selective retrieval job' : 'Select a live service first'}
      >
        Retrieve Archive
      </Button>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Create Retrieval Job</DialogTitle>
            <DialogDescription>
              Restore archived logs for a time window to query them in Logs.
            </DialogDescription>
          </DialogHeader>
          <div className="space-y-3">
            <div className="space-y-1">
              <label className="text-xs text-muted-foreground">From</label>
              <Input type="datetime-local" value={from} onChange={(e) => setFrom(e.target.value)} />
            </div>
            <div className="space-y-1">
              <label className="text-xs text-muted-foreground">To</label>
              <Input type="datetime-local" value={to} onChange={(e) => setTo(e.target.value)} />
            </div>
            <div className="space-y-1">
              <label className="text-xs text-muted-foreground">TTL hours</label>
              <Input
                type="number"
                min={1}
                max={72}
                value={ttlHours}
                onChange={(e) => setTtlHours(e.target.value)}
              />
            </div>
            <div className="space-y-1">
              <label className="text-xs text-muted-foreground">Max records (optional)</label>
              <Input
                type="number"
                min={1}
                value={maxRecords}
                onChange={(e) => setMaxRecords(e.target.value)}
                placeholder="Leave blank for default"
              />
            </div>
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setOpen(false)} disabled={loading}>
              Cancel
            </Button>
            <Button onClick={handleCreate} disabled={!canSubmit || loading}>
              {loading && <Loader2 className="h-4 w-4 mr-1 animate-spin" />}
              Create
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  )
}
