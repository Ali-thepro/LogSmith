import { apiClient } from '../client'
import type { Tenant, InvitationResponse } from '@/types'

export interface CreateTenantRequest {
  name: string
  domains?: string[]
}

export const tenantService = {
  async getUserTenants(): Promise<Tenant[]> {
    const response = await apiClient.get<Tenant[]>('/users/me/tenants')
    return response.data
  },

  async getCurrentTenant(): Promise<Tenant> {
    const response = await apiClient.get<Tenant>('/tenants/current')
    return response.data
  },

  async getTenantById(id: string): Promise<Tenant> {
    const response = await apiClient.get<Tenant>(`/tenants/${id}`)
    return response.data
  },

  async createTenant(data: CreateTenantRequest): Promise<Tenant> {
    const response = await apiClient.post<Tenant>('/tenants', data)
    return response.data
  },

  async updateTenant(id: string, data: { name?: string; hotRetentionDays?: number; coldRetentionDays?: number; domains?: string[] }): Promise<Tenant> {
    const response = await apiClient.put<Tenant>(`/tenants/${id}`, data)
    return response.data
  },

  async deleteTenant(id: string): Promise<void> {
    await apiClient.delete(`/tenants/${id}`)
  },

  async inviteUser(tenantId: string, data: { email: string; redirectUri?: string }): Promise<string> {
    const response = await apiClient.post<string>(`/tenants/${tenantId}/invite`, data)
    return response.data
  },

  async getInvitations(tenantId: string): Promise<InvitationResponse[]> {
    const response = await apiClient.get<InvitationResponse[]>(`/tenants/${tenantId}/invitations`)
    return response.data
  },

  async cancelInvitation(tenantId: string, invitationId: string): Promise<void> {
    await apiClient.delete(`/tenants/${tenantId}/invitations/${invitationId}`)
  },

  async resendInvitation(tenantId: string, invitationId: string): Promise<void> {
    await apiClient.post(`/tenants/${tenantId}/invitations/${invitationId}/resend`)
  },

  async removeMember(tenantId: string, userId: string): Promise<void> {
    await apiClient.delete(`/tenants/${tenantId}/members/${userId}`)
  },
}
