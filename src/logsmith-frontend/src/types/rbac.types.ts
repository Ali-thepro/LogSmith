export interface PermissionResponse {
  id: string
  name: string
  description: string
  category: string
}

export interface RoleResponse {
  id: string
  name: string
  description: string
  isSystem: boolean
  isImmutable: boolean
  permissions: PermissionResponse[]
  createdAt: string
  updatedAt: string
}

export interface UserRolesResponse {
  userId: string
  roles: RoleResponse[]
  effectivePermissions: string[]
}

export interface CreateRoleRequest {
  name: string
  description?: string
  permissionNames: string[]
}

export interface UpdateRoleRequest {
  name?: string
  description?: string
}

export interface SetRolePermissionsRequest {
  permissionNames: string[]
}

export interface AssignRoleRequest {
  roleId: string
}
