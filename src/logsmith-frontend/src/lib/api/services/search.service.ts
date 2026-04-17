import { apiClient } from '../client'
import type {
  LogSearchRequest, LogSearchResponse, LogEntry,
  AggregationRequest, LevelHistogramResponse, HistogramResponse,
  LevelDistributionResponse, TopValuesResponse, FieldInfo,
} from '@/types'

export const searchService = {
  async searchLogs(request: LogSearchRequest, signal?: AbortSignal): Promise<LogSearchResponse> {
    const response = await apiClient.post<LogSearchResponse>('/search/logs', request, { signal })
    return response.data
  },

  async getLogById(id: string, serviceId: string): Promise<LogEntry> {
    const response = await apiClient.get<LogEntry>(`/search/logs/${id}`, { params: { serviceId } })
    return response.data
  },

  async getLevelHistogram(
    request: AggregationRequest,
    interval: string,
    signal?: AbortSignal
  ): Promise<LevelHistogramResponse> {
    const response = await apiClient.post<LevelHistogramResponse>(
      '/search/aggregations/level-histogram',
      request,
      { params: { interval }, signal }
    )
    return response.data
  },

  async getHistogram(
    request: AggregationRequest,
    interval: string,
    signal?: AbortSignal
  ): Promise<HistogramResponse> {
    const response = await apiClient.post<HistogramResponse>(
      '/search/aggregations/histogram',
      request,
      { params: { interval }, signal }
    )
    return response.data
  },

  async getLevelDistribution(
    request: AggregationRequest,
    signal?: AbortSignal
  ): Promise<LevelDistributionResponse> {
    const response = await apiClient.post<LevelDistributionResponse>(
      '/search/aggregations/level-distribution',
      request,
      { signal }
    )
    return response.data
  },

  async getTopValues(
    request: AggregationRequest,
    field: string,
    size: number = 10,
    signal?: AbortSignal
  ): Promise<TopValuesResponse> {
    const response = await apiClient.post<TopValuesResponse>(
      '/search/aggregations/top-values',
      request,
      { params: { field, size }, signal }
    )
    return response.data
  },

  async getFields(serviceId: string, signal?: AbortSignal): Promise<FieldInfo[]> {
    const response = await apiClient.get<FieldInfo[]>(
      '/search/fields',
      { params: { serviceId }, signal }
    )
    return response.data
  },
}
