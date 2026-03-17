import { useState, useEffect, useCallback } from 'react'
import { Loader2, X } from 'lucide-react'
import { toast } from 'sonner'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { RoleAssignmentSelect } from './RoleAssignmentSelect'
import { roleService } from '@/lib/api/services/role.service'
import { usePermission } from '@/hooks/usePermission'
import type { User, RoleResponse } from '@/types'

interface MemberRolesDialogProps {
  member: User | null
  tenantId: string
  open: boolean
  onOpenChange: (open: boolean) => void
  availableRoles: RoleResponse[]
}

export function MemberRolesDialog({
  member,
  tenantId,
  open,
  onOpenChange,
  availableRoles,
}: MemberRolesDialogProps) {
  const { isAdmin } = usePermission()
  const [memberRoles, setMemberRoles] = useState<RoleResponse[]>([])
  const [loading, setLoading] = useState(false)
  const [actionInProgress, setActionInProgress] = useState<string | null>(null)

  const loadMemberRoles = useCallback(async () => {
    if (!member) return
    setLoading(true)
    try {
      const data = await roleService.getMemberRoles(tenantId, member.id)
      setMemberRoles(data.roles)
    } catch {
      toast.error('Failed to load member roles')
    } finally {
      setLoading(false)
    }
  }, [member, tenantId])

  useEffect(() => {
    if (open && member) {
      loadMemberRoles()
    }
  }, [open, member, loadMemberRoles])

  const handleAssignRole = async (roleId: string) => {
    if (!member) return
    setActionInProgress(roleId)
    try {
      await roleService.assignRole(tenantId, member.id, { roleId })
      const role = availableRoles.find((r) => r.id === roleId)
      if (role) setMemberRoles((prev) => [...prev, role])
      toast.success('Role assigned')
    } catch {
      toast.error('Failed to assign role')
    } finally {
      setActionInProgress(null)
    }
  }

  const handleRemoveRole = async (roleId: string) => {
    if (!member) return
    if (memberRoles.length <= 1) {
      toast.error('Cannot remove the last role from a member')
      return
    }
    setActionInProgress(roleId)
    try {
      await roleService.removeRole(tenantId, member.id, roleId)
      setMemberRoles((prev) => prev.filter((r) => r.id !== roleId))
      toast.success('Role removed')
    } catch {
      toast.error('Failed to remove role')
    } finally {
      setActionInProgress(null)
    }
  }

  const filteredAvailableRoles = isAdmin
    ? availableRoles
    : availableRoles.filter((r) => r.name !== 'ADMIN')

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Manage Roles</DialogTitle>
          <DialogDescription>
            Manage roles for {member?.displayName ?? member?.email}
          </DialogDescription>
        </DialogHeader>

        {loading ? (
          <div className="space-y-2">
            <Skeleton className="h-8 w-full" />
            <Skeleton className="h-8 w-full" />
          </div>
        ) : (
          <div className="space-y-4">
            <div>
              <p className="text-sm font-medium mb-2">Current Roles</p>
              {memberRoles.length === 0 ? (
                <p className="text-sm text-muted-foreground">No roles assigned</p>
              ) : (
                <div className="flex flex-wrap gap-2">
                  {memberRoles.map((role) => (
                    <Badge key={role.id} variant="secondary" className="gap-1">
                      {role.name}
                      <button
                        type="button"
                        onClick={() => handleRemoveRole(role.id)}
                        disabled={actionInProgress === role.id || memberRoles.length <= 1}
                        className="ml-1 rounded-full hover:bg-muted-foreground/20 disabled:opacity-50"
                        aria-label={`Remove ${role.name} role`}
                      >
                        {actionInProgress === role.id ? (
                          <Loader2 className="h-3 w-3 animate-spin" />
                        ) : (
                          <X className="h-3 w-3" />
                        )}
                      </button>
                    </Badge>
                  ))}
                </div>
              )}
            </div>

            <div>
              <p className="text-sm font-medium mb-2">Assign Role</p>
              <RoleAssignmentSelect
                roles={filteredAvailableRoles}
                excludeRoleIds={memberRoles.map((r) => r.id)}
                onSelect={handleAssignRole}
              />
            </div>
          </div>
        )}
      </DialogContent>
    </Dialog>
  )
}
