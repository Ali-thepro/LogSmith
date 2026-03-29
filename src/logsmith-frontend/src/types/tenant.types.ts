export interface Tenant {
  id: string
  keycloakOrgId: string
  name: string
  alias: string
  domains: string[]
  hotRetentionDays: number
  coldRetentionDays: number
}
