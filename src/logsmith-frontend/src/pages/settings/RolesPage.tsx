import { useEffect, useState, useCallback } from 'react'
import { useNavigate, Link } from 'react-router-dom'
import { Plus } from 'lucide-react'
import { toast } from 'sonner'
import { useAppDispatch, useAppSelector } from '@/store'
import { fetchTenantRoles, removeTenantRole } from '@/store/slices/rbacSlice'
import { roleService } from '@/lib/api/services/role.service'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Breadcrumb,
  BreadcrumbItem,
  BreadcrumbLink,
  BreadcrumbList,
  BreadcrumbPage,
  BreadcrumbSeparator,
} from '@/components/ui/breadcrumb'
import { PageHeader } from '@/components/layout/PageHeader'
import { PermissionGate } from '@/components/auth/PermissionGate'
import { RoleCard } from './components/RoleCard'
import { DeleteRoleDialog } from './components/DeleteRoleDialog'
import type { RoleResponse } from '@/types'

export function RolesPage() {
  const dispatch = useAppDispatch()
  const navigate = useNavigate()
  const tenantRoles = useAppSelector((state) => state.rbac.tenantRoles)
  const status = useAppSelector((state) => state.rbac.tenantRolesStatus)

  const [deleteTarget, setDeleteTarget] = useState<RoleResponse | null>(null)

  useEffect(() => {
    dispatch(fetchTenantRoles())
  }, [dispatch])

  const systemRoles = tenantRoles.filter((r) => r.isSystem)
  const customRoles = tenantRoles.filter((r) => !r.isSystem)

  const handleDelete = useCallback(async (roleId: string) => {
    try {
      await roleService.deleteRole(roleId)
      dispatch(removeTenantRole(roleId))
      toast.success('Role deleted')
    } catch {
      toast.error('Failed to delete role')
    }
  }, [dispatch])

  if (status === 'loading') {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-48" />
        <div className="space-y-4">
          <Skeleton className="h-32 w-full" />
          <Skeleton className="h-32 w-full" />
        </div>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <Breadcrumb>
        <BreadcrumbList>
          <BreadcrumbItem>
            <BreadcrumbLink asChild>
              <Link to="/settings/general">Settings</Link>
            </BreadcrumbLink>
          </BreadcrumbItem>
          <BreadcrumbSeparator />
          <BreadcrumbItem>
            <BreadcrumbPage>Roles</BreadcrumbPage>
          </BreadcrumbItem>
        </BreadcrumbList>
      </Breadcrumb>

      <PageHeader
        title="Roles & Permissions"
        description="Manage roles and their permissions for this organization"
      >
        <PermissionGate permission="role:create">
          <Button onClick={() => navigate('/settings/roles/new')}>
            <Plus className="mr-2 h-4 w-4" />
            Create Role
          </Button>
        </PermissionGate>
      </PageHeader>

      {systemRoles.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-sm font-medium text-muted-foreground">System Roles</h3>
          <div className="grid gap-3">
            {systemRoles.map((role) => (
              <RoleCard key={role.id} role={role} />
            ))}
          </div>
        </div>
      )}

      <div className="space-y-3">
        <h3 className="text-sm font-medium text-muted-foreground">Custom Roles</h3>
        {customRoles.length === 0 ? (
          <p className="text-sm text-muted-foreground py-4">
            No custom roles yet. Create one to define specific permission sets.
          </p>
        ) : (
          <div className="grid gap-3">
            {customRoles.map((role) => (
              <RoleCard
                key={role.id}
                role={role}
                onDelete={(r) => setDeleteTarget(r)}
              />
            ))}
          </div>
        )}
      </div>

      <DeleteRoleDialog
        role={deleteTarget}
        open={deleteTarget !== null}
        onOpenChange={(open) => { if (!open) setDeleteTarget(null) }}
        onConfirm={handleDelete}
      />
    </div>
  )
}
