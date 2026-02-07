import { apiClient } from '../client'
import type { User, Tenant } from '@/types'

export const userService = {
  async getCurrentUser(): Promise<User> {
    const response = await apiClient.get<User>('/users/me')
    return response.data
  },

  async getUsersInTenant(): Promise<User[]> {
    const response = await apiClient.get<User[]>('/users')
    return response.data
  },

  async getUserById(id: string): Promise<User> {
    const response = await apiClient.get<User>(`/users/${id}`)
    return response.data
  },

  async getUserTenants(id: string): Promise<Tenant[]> {
    const response = await apiClient.get<Tenant[]>(`/users/${id}/tenants`)
    return response.data
  },

  async updateUser(id: string, data: { firstName?: string; lastName?: string }): Promise<User> {
    const response = await apiClient.put<User>(`/users/${id}`, data)
    return response.data
  },
}
