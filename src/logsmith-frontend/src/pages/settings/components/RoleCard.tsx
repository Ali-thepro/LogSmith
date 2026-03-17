import { Pencil, Trash2, Eye } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { PermissionGate } from '@/components/auth/PermissionGate'
import type { RoleResponse } from '@/types'

interface RoleCardProps {
  role: RoleResponse
  onDelete?: (role: RoleResponse) => void
}

export function RoleCard({ role, onDelete }: RoleCardProps) {
  const navigate = useNavigate()

  return (
    <Card>
      <CardHeader className="flex flex-row items-start justify-between space-y-0 pb-2">
        <div className="space-y-1">
          <CardTitle className="text-base">{role.name}</CardTitle>
          {role.description && (
            <p className="text-sm text-muted-foreground">{role.description}</p>
          )}
        </div>
        <div className="flex items-center gap-2">
          {role.isSystem && <Badge variant="secondary">System</Badge>}
          {role.isImmutable && <Badge variant="outline">Immutable</Badge>}
        </div>
      </CardHeader>
      <CardContent>
        <div className="flex items-center justify-between">
          <p className="text-sm text-muted-foreground">
            {role.permissions.length} {role.permissions.length === 1 ? 'permission' : 'permissions'}
          </p>
          <div className="flex gap-1">
            {role.isImmutable ? (
              <Button
                variant="ghost"
                size="sm"
                onClick={() => navigate(`/settings/roles/${role.id}/edit`)}
              >
                <Eye className="h-4 w-4 mr-1" />
                View
              </Button>
            ) : (
              <>
                <PermissionGate permission="role:update">
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => navigate(`/settings/roles/${role.id}/edit`)}
                  >
                    <Pencil className="h-4 w-4 mr-1" />
                    Edit
                  </Button>
                </PermissionGate>
                {!role.isSystem && (
                  <PermissionGate permission="role:delete">
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => onDelete?.(role)}
                    >
                      <Trash2 className="h-4 w-4 mr-1" />
                      Delete
                    </Button>
                  </PermissionGate>
                )}
              </>
            )}
          </div>
        </div>
      </CardContent>
    </Card>
  )
}
