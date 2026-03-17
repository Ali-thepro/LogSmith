import { useState, useEffect } from 'react'
import { useNavigate, useParams, Link } from 'react-router-dom'
import { Loader2 } from 'lucide-react'
import { toast } from 'sonner'
import { useAppDispatch, useAppSelector } from '@/store'
import { fetchAllPermissions } from '@/store/slices/rbacSlice'
import { roleService } from '@/lib/api/services/role.service'
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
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
import { PermissionEditor } from './components/PermissionEditor'
import type { RoleResponse } from '@/types'

export function RoleEditorPage() {
  const { roleId } = useParams<{ roleId: string }>()
  const isEditMode = Boolean(roleId)
  const navigate = useNavigate()
  const dispatch = useAppDispatch()

  const allPermissions = useAppSelector((state) => state.rbac.allPermissions)
  const allPermissionsStatus = useAppSelector((state) => state.rbac.allPermissionsStatus)

  const [role, setRole] = useState<RoleResponse | null>(null)
  const [loading, setLoading] = useState(isEditMode)
  const [saving, setSaving] = useState(false)
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [selectedPermissions, setSelectedPermissions] = useState<string[]>([])
  const [nameError, setNameError] = useState('')

  useEffect(() => {
    if (allPermissionsStatus === 'idle') {
      dispatch(fetchAllPermissions())
    }
  }, [allPermissionsStatus, dispatch])

  useEffect(() => {
    if (!roleId) return

    let cancelled = false

    async function loadRole() {
      try {
        const data = await roleService.getRoleById(roleId!)
        if (!cancelled) {
          setRole(data)
          setName(data.name)
          setDescription(data.description ?? '')
          setSelectedPermissions(data.permissions.map((p) => p.name))
        }
      } catch {
        if (!cancelled) {
          toast.error('Failed to load role')
          navigate('/settings/roles')
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    loadRole()
    return () => { cancelled = true }
  }, [roleId, navigate])

  const isImmutable = role?.isImmutable ?? false

  const handleSave = async () => {
    setNameError('')

    if (!name.trim()) {
      setNameError('Role name is required')
      return
    }

    if (selectedPermissions.length === 0) {
      toast.error('At least one permission is required')
      return
    }

    setSaving(true)
    try {
      if (isEditMode && roleId) {
        await roleService.updateRole(roleId, {
          name: name.trim(),
          description: description.trim() || undefined,
        })
        await roleService.setRolePermissions(roleId, {
          permissionNames: selectedPermissions,
        })
        toast.success('Role updated')
      } else {
        await roleService.createRole({
          name: name.trim(),
          description: description.trim() || undefined,
          permissionNames: selectedPermissions,
        })
        toast.success('Role created')
      }
      navigate('/settings/roles')
    } catch {
      toast.error(isEditMode ? 'Failed to update role' : 'Failed to create role')
    } finally {
      setSaving(false)
    }
  }

  if (loading || allPermissionsStatus === 'loading') {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-48" />
        <Skeleton className="h-64 w-full" />
      </div>
    )
  }

  const pageTitle = isImmutable
    ? `View Role: ${role?.name}`
    : isEditMode
      ? 'Edit Role'
      : 'Create Role'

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
            <BreadcrumbLink asChild>
              <Link to="/settings/roles">Roles</Link>
            </BreadcrumbLink>
          </BreadcrumbItem>
          <BreadcrumbSeparator />
          <BreadcrumbItem>
            <BreadcrumbPage>
              {isEditMode ? (role?.name ?? 'Edit Role') : 'New Role'}
            </BreadcrumbPage>
          </BreadcrumbItem>
        </BreadcrumbList>
      </Breadcrumb>

      <PageHeader
        title={pageTitle}
        description={
          isImmutable
            ? 'This role is immutable and cannot be modified'
            : isEditMode
              ? 'Update role details and permissions'
              : 'Define a new role with specific permissions'
        }
      />

      <Card>
        <CardHeader>
          <CardTitle>Role Details</CardTitle>
          <CardDescription>Basic information about this role</CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="space-y-2">
            <label htmlFor="role-name" className="text-sm font-medium">
              Name
            </label>
            <Input
              id="role-name"
              value={name}
              onChange={(e) => {
                setName(e.target.value)
                setNameError('')
              }}
              placeholder="e.g. Log Viewer"
              disabled={isImmutable}
            />
            {nameError && <p className="text-sm text-destructive">{nameError}</p>}
          </div>
          <div className="space-y-2">
            <label htmlFor="role-description" className="text-sm font-medium">
              Description
            </label>
            <Input
              id="role-description"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Optional description"
              disabled={isImmutable}
            />
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Permissions</CardTitle>
          <CardDescription>
            {isImmutable
              ? 'Permissions assigned to this role'
              : 'Select the permissions for this role'}
          </CardDescription>
        </CardHeader>
        <CardContent>
          <PermissionEditor
            allPermissions={allPermissions}
            selectedPermissions={selectedPermissions}
            onPermissionsChange={setSelectedPermissions}
            disabled={isImmutable}
          />
        </CardContent>
      </Card>

      {!isImmutable && (
        <div className="flex justify-end gap-3">
          <Button variant="outline" onClick={() => navigate('/settings/roles')}>
            Cancel
          </Button>
          <Button onClick={handleSave} disabled={saving}>
            {saving && <Loader2 className="mr-2 h-4 w-4 animate-spin" />}
            {isEditMode ? 'Save Changes' : 'Create Role'}
          </Button>
        </div>
      )}
    </div>
  )
}
