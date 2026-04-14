import { useEffect, useMemo, useState } from 'react'
import { retrievalService } from '@/lib/api/services/retrieval.service'
import { serviceService } from '@/lib/api/services/service.service'
import { toRestoreServiceId } from '@/lib/logs/service-target'
import type { RetrievalJob, Service } from '@/types'

function formatWindow(from: string, to: string): string {
  const fromDate = new Date(from)
  const toDate = new Date(to)
  const fmt = (d: Date) => `${d.toLocaleString('en', { month: 'short' })} ${d.getDate()} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
  return `${fmt(fromDate)} -> ${fmt(toDate)}`
}

function formatExpiry(expiresAt: string): string {
  const now = Date.now()
  const target = new Date(expiresAt).getTime()
  const days = Math.max(Math.ceil((target - now) / (24 * 60 * 60 * 1000)), 0)
  return `Expires in ${days} day${days === 1 ? '' : 's'}`
}

export interface ArchiveSelectorOption {
  value: string
  label: string
  group: string
  description?: string
  badge?: string
}

export interface UseArchiveTargetsResult {
  options: ArchiveSelectorOption[]
  archivesByTarget: Map<string, RetrievalJob>
  loading: boolean
  error: string | null
}

export function useArchiveTargets(refreshSeed: number = 0): UseArchiveTargetsResult {
  const [services, setServices] = useState<Service[]>([])
  const [jobs, setJobs] = useState<RetrievalJob[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const controller = new AbortController()
    /* eslint-disable react-hooks/set-state-in-effect -- reset request state when refetch is triggered */
    setLoading(true)
    setError(null)
    /* eslint-enable react-hooks/set-state-in-effect */

    Promise.all([
      serviceService.getServices(),
      retrievalService.listJobs({ status: 'COMPLETED', page: 0, size: 200 }, controller.signal),
    ])
      .then(([serviceResult, jobResult]) => {
        if (controller.signal.aborted) return
        setServices(serviceResult)
        setJobs(jobResult.items)
        setLoading(false)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setError(err instanceof Error ? err.message : 'Failed to load archive targets')
        setLoading(false)
      })

    return () => controller.abort()
  }, [refreshSeed])

  const archivesByTarget = useMemo(() => {
    const map = new Map<string, RetrievalJob>()
    for (const job of jobs) {
      map.set(toRestoreServiceId(job.jobId), job)
    }
    return map
  }, [jobs])

  const options = useMemo(() => {
    const serviceOptions: ArchiveSelectorOption[] = services.map((s) => ({
      value: s.id,
      label: s.name,
      group: 'Services',
    }))

    const archiveOptions: ArchiveSelectorOption[] = jobs.map((job) => ({
      value: toRestoreServiceId(job.jobId),
      label: `${job.serviceName} · ${formatWindow(job.from, job.to)}`,
      description: `${job.jobId.slice(0, 8)} · ${formatExpiry(job.expiresAt)}`,
      group: 'Restored Archives',
    }))

    return [...serviceOptions, ...archiveOptions]
  }, [services, jobs])

  return { options, archivesByTarget, loading, error }
}
