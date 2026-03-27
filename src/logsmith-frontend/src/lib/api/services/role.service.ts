import { apiClient } from '../client'
import type {
  PermissionResponse,
  RoleResponse,
  UserRolesResponse,
  CreateRoleRequest,
  UpdateRoleRequest,
  SetRolePermissionsRequest,
  AssignRoleRequest,
} from '@/types'

export const roleService = {
  async getAllPermissions(): Promise<PermissionResponse[]> {
    const response = await apiClient.get<PermissionResponse[]>('/roles/permissions')
    return response.data
  },

  async getTenantRoles(): Promise<RoleResponse[]> {
    const response = await apiClient.get<RoleResponse[]>('/roles')
    return response.data
  },

  async getRoleById(id: string): Promise<RoleResponse> {
    const response = await apiClient.get<RoleResponse>(`/roles/${id}`)
    return response.data
  },

  async createRole(data: CreateRoleRequest): Promise<RoleResponse> {
    const response = await apiClient.post<RoleResponse>('/roles', data)
    return response.data
  },

  async updateRole(id: string, data: UpdateRoleRequest): Promise<RoleResponse> {
    const response = await apiClient.put<RoleResponse>(`/roles/${id}`, data)
    return response.data
  },

  async setRolePermissions(id: string, data: SetRolePermissionsRequest): Promise<RoleResponse> {
    const response = await apiClient.put<RoleResponse>(`/roles/${id}/permissions`, data)
    return response.data
  },

  async deleteRole(id: string): Promise<void> {
    await apiClient.delete(`/roles/${id}`)
  },

  async getUserPermissions(): Promise<UserRolesResponse> {
    const response = await apiClient.get<UserRolesResponse>('/users/me/permissions')
    return response.data
  },

  async getMemberRoles(tenantId: string, userId: string): Promise<UserRolesResponse> {
    const response = await apiClient.get<UserRolesResponse>(
      `/tenants/${tenantId}/members/${userId}/roles`
    )
    return response.data
  },

  async assignRole(tenantId: string, userId: string, data: AssignRoleRequest): Promise<void> {
    await apiClient.post(`/tenants/${tenantId}/members/${userId}/roles`, data)
  },

  async removeRole(tenantId: string, userId: string, roleId: string): Promise<void> {
    await apiClient.delete(`/tenants/${tenantId}/members/${userId}/roles/${roleId}`)
  },
}
