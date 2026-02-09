import { apiClient } from '../client'

export interface RegisterRequest {
  email: string
  password: string
  firstName: string
  lastName: string
  tenantName: string
}

export interface RegisterResponse {
  userId: string
  email: string
  tenantId: string
  tenantName: string
  tenantAlias: string
  message: string
}

export const authService = {
  async register(data: RegisterRequest): Promise<RegisterResponse> {
    const response = await apiClient.post<RegisterResponse>('/auth/register', data)
    return response.data
  },
}
