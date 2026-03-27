export interface PermissionCategory {
  key: string
  label: string
}

export const permissionCategories: PermissionCategory[] = [
  { key: 'tenant', label: 'Tenant Management' },
  { key: 'user', label: 'User Management' },
  { key: 'role', label: 'Role Management' },
  { key: 'service', label: 'Service Management' },
  { key: 'parser', label: 'Parser Management' },
  { key: 'ingestion_key', label: 'Ingestion Keys' },
  { key: 'log', label: 'Log Access' },
  { key: 'alert', label: 'Alert Management' },
]
