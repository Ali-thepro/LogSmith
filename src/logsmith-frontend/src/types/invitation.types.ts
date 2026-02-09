export type InvitationStatus = 'PENDING' | 'EXPIRED'

export interface InvitationResponse {
  id: string
  tenantId: string
  email: string
  firstName: string
  lastName: string
  sentDate: string
  expiresAt: string
  status: InvitationStatus
  inviteLink: string
}
