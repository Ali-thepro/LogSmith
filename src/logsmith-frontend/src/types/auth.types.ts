export interface User {
  id: string
  email: string
  displayName: string
  firstName: string
  lastName: string
  tenants: UserTenant[]
  isActive: boolean
}

export interface UserTenant {
  id: string
  name: string
  alias: string
}

export interface TokenData {
  sub: string
  email?: string
  preferred_username?: string
  exp: number
  iat: number
  iss: string
  organization?: string
  organization_roles?: Record<string, { roles: string[]; permissions: string[] }>
}
