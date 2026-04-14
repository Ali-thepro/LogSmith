import { apiClient } from '../client'
import type { CreateRetrievalJobRequest, RetrievalJob, RetrievalJobListResponse } from '@/types'

export const retrievalService = {
  async listJobs(params?: {
    serviceId?: string
    status?: string
    page?: number
    size?: number
  }, signal?: AbortSignal): Promise<RetrievalJobListResponse> {
    const response = await apiClient.get<RetrievalJobListResponse>(
      '/selective-retrieval/jobs',
      { params, signal }
    )
    return response.data
  },

  async getJob(jobId: string, signal?: AbortSignal): Promise<RetrievalJob> {
    const response = await apiClient.get<RetrievalJob>(
      `/selective-retrieval/jobs/${jobId}`,
      { signal }
    )
    return response.data
  },

  async createJob(request: CreateRetrievalJobRequest): Promise<RetrievalJob> {
    const response = await apiClient.post<RetrievalJob>(
      '/selective-retrieval/jobs',
      request
    )
    return response.data
  },
}
