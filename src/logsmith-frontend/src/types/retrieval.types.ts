export type RetrievalJobStatus =
  | 'QUEUED'
  | 'RUNNING'
  | 'COMPLETED'
  | 'FAILED'
  | 'CANCELLING'
  | 'CANCELLED'
  | 'DELETING'
  | 'EXPIRED'
  | 'DELETE_FAILED'

export interface RetrievalJobProgress {
  recordsScanned: number
  recordsMatched: number
  recordsIndexed: number
}

export interface RetrievalJob {
  jobId: string
  serviceId: string
  serviceName: string
  status: RetrievalJobStatus
  progress: RetrievalJobProgress
  restoreIndex: string
  from: string
  to: string
  ttlHours: number
  createdAt: string
  expiresAt: string
  truncated: boolean
  errorMessage: string | null
}

export interface RetrievalJobListResponse {
  items: RetrievalJob[]
  page: number
  size: number
  total: number
}

export interface CreateRetrievalJobRequest {
  serviceId: string
  from: string
  to: string
  ttlHours: number
  maxRecords?: number
}
