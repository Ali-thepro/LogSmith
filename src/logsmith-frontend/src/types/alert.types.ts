export type AlertType = 'THRESHOLD' | 'SILENCE'
export type AlertStatus = 'ENABLED' | 'DISABLED'
export type NotificationChannelType = 'EMAIL'
export type NotificationStatus = 'SUCCESS' | 'PARTIAL_FAILURE' | 'FAILED'

export interface AlertChannel {
  id?: string
  type: NotificationChannelType
  target: string
}

export interface AlertRule {
  id: string
  name: string
  description?: string
  type: AlertType
  status: AlertStatus
  serviceId?: string
  serviceName?: string
  query: string
  threshold?: number
  windowSeconds: number
  cooldownSeconds: number
  lastFiredAt?: string
  createdBy: string
  createdByEmail?: string
  channels: AlertChannel[]
  createdAt: string
  updatedAt: string
}

export interface AlertRuleFire {
  id: string
  alertRuleId: string
  firedAt: string
  evaluatedCount: number
  windowSeconds: number
  notificationStatus: NotificationStatus
  errorMessage?: string
  createdAt: string
}

export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  size: number
  number: number
  first: boolean
  last: boolean
  empty: boolean
  numberOfElements: number
}

export interface CreateAlertRuleRequest {
  name: string
  description?: string
  type: AlertType
  serviceId?: string
  query: string
  threshold?: number
  windowSeconds: number
  cooldownSeconds: number
  channels: { type: NotificationChannelType; target: string }[]
}

export type UpdateAlertRuleRequest = Partial<CreateAlertRuleRequest>
export interface UpdateAlertStatusRequest { status: AlertStatus }
