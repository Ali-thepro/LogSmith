import { apiClient } from '../client'
import type {
  Service,
  CreateServiceRequest,
  UpdateServiceRequest,
  ParserProfile,
  CreateParserProfileRequest,
  UpdateParserProfileRequest,
  ParserProfileHistory,
  PreviewParserProfileRequest,
  PreviewParserProfileResponse,
  DetectFormatRequest,
  DetectionResultResponse,
  ParserTemplate,
  IngestionKey,
  CreateIngestionKeyRequest,
} from '@/types'

export const serviceService = {
  async getServices(): Promise<Service[]> {
    const response = await apiClient.get<Service[]>('/services')
    return response.data
  },

  async getService(id: string): Promise<Service> {
    const response = await apiClient.get<Service>(`/services/${id}`)
    return response.data
  },

  async createService(data: CreateServiceRequest): Promise<Service> {
    const response = await apiClient.post<Service>('/services', data)
    return response.data
  },

  async updateService(id: string, data: UpdateServiceRequest): Promise<Service> {
    const response = await apiClient.put<Service>(`/services/${id}`, data)
    return response.data
  },

  async deleteService(id: string): Promise<void> {
    await apiClient.delete(`/services/${id}`)
  },
}

export const parserProfileService = {
  async getProfiles(): Promise<ParserProfile[]> {
    const response = await apiClient.get<ParserProfile[]>('/parser-profiles')
    return response.data
  },

  async getProfile(id: string): Promise<ParserProfile> {
    const response = await apiClient.get<ParserProfile>(`/parser-profiles/${id}`)
    return response.data
  },

  async createProfile(data: CreateParserProfileRequest): Promise<ParserProfile> {
    const response = await apiClient.post<ParserProfile>('/parser-profiles', data)
    return response.data
  },

  async updateProfile(id: string, data: UpdateParserProfileRequest): Promise<ParserProfile> {
    const response = await apiClient.put<ParserProfile>(`/parser-profiles/${id}`, data)
    return response.data
  },

  async deleteProfile(id: string): Promise<void> {
    await apiClient.delete(`/parser-profiles/${id}`)
  },

  async getHistory(id: string): Promise<ParserProfileHistory[]> {
    const response = await apiClient.get<ParserProfileHistory[]>(`/parser-profiles/${id}/history`)
    return response.data
  },

  async rollback(id: string, version: number): Promise<ParserProfile> {
    const response = await apiClient.post<ParserProfile>(`/parser-profiles/${id}/rollback/${version}`)
    return response.data
  },

  async preview(data: PreviewParserProfileRequest): Promise<PreviewParserProfileResponse> {
    const response = await apiClient.post<PreviewParserProfileResponse>('/parser-profiles/preview', data)
    return response.data
  },

  async detect(data: DetectFormatRequest): Promise<DetectionResultResponse> {
    const response = await apiClient.post<DetectionResultResponse>('/parser-profiles/detect', data)
    return response.data
  },

  async getTemplates(): Promise<ParserTemplate[]> {
    const response = await apiClient.get<ParserTemplate[]>('/parser-profiles/templates')
    return response.data
  },

  async getTemplate(id: string): Promise<ParserTemplate> {
    const response = await apiClient.get<ParserTemplate>(`/parser-profiles/templates/${id}`)
    return response.data
  },
}

export const ingestionKeyService = {
  async getKeys(serviceId?: string): Promise<IngestionKey[]> {
    const params = serviceId ? { serviceId } : {}
    const response = await apiClient.get<IngestionKey[]>('/ingestion-keys', { params })
    return response.data
  },

  async createKey(data: CreateIngestionKeyRequest): Promise<IngestionKey> {
    const response = await apiClient.post<IngestionKey>('/ingestion-keys', data)
    return response.data
  },

  async deleteKey(id: string): Promise<void> {
    await apiClient.delete(`/ingestion-keys/${id}`)
  },
}
