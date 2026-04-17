import { apiClient } from '../client'
import type {
  AlertRule,
  AlertRuleFire,
  CreateAlertRuleRequest,
  UpdateAlertRuleRequest,
  UpdateAlertStatusRequest,
  Page,
} from '@/types'

export interface AlertFireSummary {
  totalFires24h: number
  successCount: number
  failureCount: number
}

export interface AlertFireStats {
  fireCount7d: number
  lastFiredAt: string | null
  successRate: number
}

export const alertService = {
  async getAlertRules(page = 0, size = 20): Promise<Page<AlertRule>> {
    const response = await apiClient.get<Page<AlertRule>>(
      `/alert-rules?page=${page}&size=${size}`)
    return response.data
  },

  async getAlertRule(id: string): Promise<AlertRule> {
    const response = await apiClient.get<AlertRule>(`/alert-rules/${id}`)
    return response.data
  },

  async createAlertRule(data: CreateAlertRuleRequest): Promise<AlertRule> {
    const response = await apiClient.post<AlertRule>('/alert-rules', data)
    return response.data
  },

  async updateAlertRule(id: string, data: UpdateAlertRuleRequest): Promise<AlertRule> {
    const response = await apiClient.put<AlertRule>(`/alert-rules/${id}`, data)
    return response.data
  },

  async deleteAlertRule(id: string): Promise<void> {
    await apiClient.delete(`/alert-rules/${id}`)
  },

  async updateStatus(id: string, data: UpdateAlertStatusRequest): Promise<AlertRule> {
    const response = await apiClient.patch<AlertRule>(`/alert-rules/${id}/status`, data)
    return response.data
  },

  async getHistory(id: string, page = 0, size = 20): Promise<Page<AlertRuleFire>> {
    const response = await apiClient.get<Page<AlertRuleFire>>(
      `/alert-rules/${id}/history?page=${page}&size=${size}`)
    return response.data
  },

  async validateQuery(query: string): Promise<{ valid: boolean; error: string | null }> {
    const response = await apiClient.post<{ valid: boolean; error: string | null }>(
      '/alert-rules/validate-query',
      { query }
    )
    return response.data
  },

  async getFireSummary(signal?: AbortSignal): Promise<AlertFireSummary> {
    const response = await apiClient.get<AlertFireSummary>(
      '/alert-rules/fires/summary',
      { signal }
    )
    return response.data
  },

  async getRuleFireStats(id: string, signal?: AbortSignal): Promise<AlertFireStats> {
    const response = await apiClient.get<AlertFireStats>(
      `/alert-rules/${id}/fires/stats`,
      { signal }
    )
    return response.data
  },
}
