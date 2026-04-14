import { useCallback, useEffect, useMemo, useState } from 'react'
import { retrievalService } from '@/lib/api/services/retrieval.service'
import type { RetrievalJob, RetrievalJobStatus } from '@/types'

const TERMINAL_STATUSES: RetrievalJobStatus[] = [
  'COMPLETED',
  'FAILED',
  'CANCELLED',
  'EXPIRED',
  'DELETE_FAILED',
]

function isTerminal(status: RetrievalJobStatus): boolean {
  return TERMINAL_STATUSES.includes(status)
}

export interface UseSelectiveRetrievalJobsResult {
  jobs: RetrievalJob[]
  selectedJob: RetrievalJob | null
  selectedJobId: string | null
  loading: boolean
  polling: boolean
  error: string | null
  setSelectedJobId: (jobId: string | null) => void
  refresh: () => Promise<void>
  onJobCreated: (job: RetrievalJob) => void
}

export function useSelectiveRetrievalJobs(serviceId?: string): UseSelectiveRetrievalJobsResult {
  const [jobs, setJobs] = useState<RetrievalJob[]>([])
  const [selectedJobId, setSelectedJobId] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [refreshToken, setRefreshToken] = useState(0)
  const polling = jobs.some((job) => !isTerminal(job.status))

  const fetchJobs = useCallback(async (signal?: AbortSignal) => {
    const result = await retrievalService.listJobs(
      { serviceId, page: 0, size: 100 },
      signal
    )
    return result.items
  }, [serviceId])

  useEffect(() => {
    const controller = new AbortController()
    /* eslint-disable react-hooks/set-state-in-effect -- reset request state before async fetch */
    setLoading(true)
    setError(null)
    /* eslint-enable react-hooks/set-state-in-effect */

    fetchJobs(controller.signal)
      .then((items) => {
        if (controller.signal.aborted) return
        setJobs(items)
        setSelectedJobId((prev) => prev ?? items[0]?.jobId ?? null)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setError(err instanceof Error ? err.message : 'Failed to load retrieval jobs')
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setLoading(false)
        }
      })

    return () => controller.abort()
  }, [fetchJobs, refreshToken])

  useEffect(() => {
    if (!polling) {
      return
    }
    let active = true
    const timer = window.setInterval(async () => {
      try {
        const items = await fetchJobs()
        if (!active) return
        setJobs(items)
      } catch {
        if (!active) return
      }
    }, 4000)

    return () => {
      active = false
      window.clearInterval(timer)
    }
  }, [fetchJobs, polling])

  const refresh = useCallback(async () => {
    setRefreshToken((v) => v + 1)
  }, [])

  const onJobCreated = useCallback((job: RetrievalJob) => {
    setSelectedJobId(job.jobId)
    setRefreshToken((v) => v + 1)
  }, [])

  const selectedJob = useMemo(
    () => jobs.find((job) => job.jobId === selectedJobId) ?? null,
    [jobs, selectedJobId]
  )

  return {
    jobs,
    selectedJob,
    selectedJobId,
    loading,
    polling,
    error,
    setSelectedJobId,
    refresh,
    onJobCreated,
  }
}
