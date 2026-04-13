import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { VirtualizedCombobox } from '@/components/ui/virtualized-combobox'
import { CreateRetrievalJobDialog } from '@/components/logs/retrieval/CreateRetrievalJobDialog'
import { JobList } from '@/components/retrieval/JobList'
import { JobDetailsPanel } from '@/components/retrieval/JobDetailsPanel'
import { serviceService } from '@/lib/api/services/service.service'
import { toRestoreServiceId } from '@/lib/logs/service-target'
import { useSelectiveRetrievalJobs } from '@/hooks/retrieval/useSelectiveRetrievalJobs'
import type { RetrievalJob, Service } from '@/types'

export function SelectiveRetrievalPage() {
  const navigate = useNavigate()
  const [services, setServices] = useState<Service[]>([])
  const [selectedServiceId, setSelectedServiceId] = useState<string | null>(null)
  const jobsState = useSelectiveRetrievalJobs(selectedServiceId ?? undefined)

  useEffect(() => {
    serviceService.getServices().then((items) => {
      setServices(items)
      setSelectedServiceId((current) => current ?? items[0]?.id ?? null)
    }).catch(() => {})
  }, [])

  const serviceOptions = useMemo(
    () => services.map((s) => ({ value: s.id, label: s.name })),
    [services]
  )

  useEffect(() => {
    if (!jobsState.selectedJobId && jobsState.jobs[0]) {
      jobsState.setSelectedJobId(jobsState.jobs[0].jobId)
    }
  }, [jobsState.jobs, jobsState.selectedJobId, jobsState.setSelectedJobId])

  const selectedJob = useMemo(
    () => jobsState.jobs.find((job) => job.jobId === jobsState.selectedJobId) ?? null,
    [jobsState.jobs, jobsState.selectedJobId]
  )

  const handleOpenLogs = (job: RetrievalJob) => {
    const params = new URLSearchParams({
      from: job.from,
      to: job.to,
      preset: 'custom',
    })
    navigate(`/logs/${toRestoreServiceId(job.jobId)}?${params.toString()}`)
  }

  return (
    <div className="-m-6 flex flex-col" style={{ height: 'calc(100% + 48px)' }}>
      <div className="flex items-center gap-2 px-3 py-2 border-b border-border shrink-0">
        <VirtualizedCombobox
          options={serviceOptions}
          value={selectedServiceId ?? ''}
          onChange={setSelectedServiceId}
          searchPlaceholder="Filter by service..."
          className="w-[320px]"
        />
        <CreateRetrievalJobDialog
          serviceId={selectedServiceId ?? undefined}
          onCreated={jobsState.onJobCreated}
        />
      </div>

      <div className="flex-1 min-h-0 grid grid-cols-[360px_1fr]">
        <JobList
          jobs={jobsState.jobs}
          selectedJobId={jobsState.selectedJobId}
          loading={jobsState.loading}
          error={jobsState.error}
          polling={jobsState.polling}
          onSelect={jobsState.setSelectedJobId}
          onRefresh={() => {
            void jobsState.refresh()
          }}
        />
        <JobDetailsPanel job={selectedJob} onOpenLogs={handleOpenLogs} />
      </div>
    </div>
  )
}
