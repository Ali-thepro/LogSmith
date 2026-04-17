import { apiClient } from '../client'

export interface DashboardVolumeBucket {
  timestamp: string
  count: number
}

export interface DashboardServiceSeries {
  serviceId: string
  buckets: DashboardVolumeBucket[]
}

export interface DashboardVolumeResponse {
  services: DashboardServiceSeries[]
}

export interface ServiceSummary {
  serviceId: string
  totalLogs24h: number
  lastLogTimestamp: string | null
}

export interface ServicesSummaryResponse {
  services: ServiceSummary[]
}

export interface RecentAlertFire {
  id: string
  alertRuleId: string
  alertRuleName: string
  serviceId: string | null
  serviceName: string | null
  firedAt: string
  evaluatedCount: number
  notificationStatus: 'SUCCESS' | 'PARTIAL_FAILURE' | 'FAILED'
}

export const dashboardService = {
  async getVolume(interval: string = '1h', signal?: AbortSignal): Promise<DashboardVolumeResponse> {
    const res = await apiClient.get<DashboardVolumeResponse>(
      '/search/aggregations/dashboard/volume',
      { params: { interval }, signal }
    )
    return res.data
  },

  async getServicesSummary(signal?: AbortSignal): Promise<ServicesSummaryResponse> {
    const res = await apiClient.get<ServicesSummaryResponse>(
      '/search/aggregations/dashboard/services-summary',
      { signal }
    )
    return res.data
  },

  async getRecentFires(limit: number = 5, signal?: AbortSignal): Promise<RecentAlertFire[]> {
    const res = await apiClient.get<RecentAlertFire[]>(
      '/alert-rules/fires/recent',
      { params: { limit }, signal }
    )
    return res.data
  },
}
