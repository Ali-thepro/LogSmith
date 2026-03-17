import { useMemo, useCallback } from 'react'
import { Button } from '@/components/ui/button'
import { PermissionCategoryGroup } from './PermissionCategoryGroup'
import { permissionCategories } from '@/lib/rbac/permission-categories'
import type { PermissionResponse } from '@/types'

interface PermissionEditorProps {
  allPermissions: PermissionResponse[]
  selectedPermissions: string[]
  onPermissionsChange: (permissions: string[]) => void
  disabled?: boolean
}

export function PermissionEditor({
  allPermissions,
  selectedPermissions,
  onPermissionsChange,
  disabled = false,
}: PermissionEditorProps) {
  const selectedSet = useMemo(() => new Set(selectedPermissions), [selectedPermissions])

  const groupedPermissions = useMemo(() => {
    const groups = new Map<string, PermissionResponse[]>()
    for (const perm of allPermissions) {
      const existing = groups.get(perm.category) ?? []
      groups.set(perm.category, [...existing, perm])
    }
    return groups
  }, [allPermissions])

  const handleTogglePermission = useCallback(
    (permissionName: string) => {
      const next = selectedSet.has(permissionName)
        ? selectedPermissions.filter((p) => p !== permissionName)
        : [...selectedPermissions, permissionName]
      onPermissionsChange(next)
    },
    [selectedPermissions, selectedSet, onPermissionsChange]
  )

  const handleToggleCategory = useCallback(
    (permissionNames: string[], selectAll: boolean) => {
      const nameSet = new Set(permissionNames)
      if (selectAll) {
        const merged = new Set([...selectedPermissions, ...permissionNames])
        onPermissionsChange([...merged])
      } else {
        onPermissionsChange(selectedPermissions.filter((p) => !nameSet.has(p)))
      }
    },
    [selectedPermissions, onPermissionsChange]
  )

  const handleSelectAll = () => {
    onPermissionsChange(allPermissions.map((p) => p.name))
  }

  const handleClearAll = () => {
    onPermissionsChange([])
  }

  return (
    <div className="space-y-3">
      <div className="flex items-center justify-between">
        <p className="text-sm text-muted-foreground">
          {selectedPermissions.length} of {allPermissions.length} permissions selected
        </p>
        {!disabled && (
          <div className="flex gap-2">
            <Button type="button" variant="outline" size="sm" onClick={handleSelectAll}>
              Select All
            </Button>
            <Button type="button" variant="outline" size="sm" onClick={handleClearAll}>
              Clear All
            </Button>
          </div>
        )}
      </div>
      <div className="space-y-1 rounded-md border p-2">
        {permissionCategories.map((category) => {
          const perms = groupedPermissions.get(category.key)
          if (!perms || perms.length === 0) return null
          return (
            <PermissionCategoryGroup
              key={category.key}
              category={category}
              permissions={perms}
              selectedPermissions={selectedSet}
              onTogglePermission={handleTogglePermission}
              onToggleCategory={handleToggleCategory}
              disabled={disabled}
            />
          )
        })}
      </div>
    </div>
  )
}
