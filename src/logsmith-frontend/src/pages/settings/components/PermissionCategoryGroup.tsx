import { useState } from 'react'
import { ChevronRight } from 'lucide-react'
import {
  Collapsible,
  CollapsibleContent,
  CollapsibleTrigger,
} from '@/components/ui/collapsible'
import { Checkbox } from '@/components/ui/checkbox'
import { Badge } from '@/components/ui/badge'
import type { PermissionResponse } from '@/types'
import type { PermissionCategory } from '@/lib/rbac/permission-categories'

interface PermissionCategoryGroupProps {
  category: PermissionCategory
  permissions: PermissionResponse[]
  selectedPermissions: Set<string>
  onTogglePermission: (permissionName: string) => void
  onToggleCategory: (permissionNames: string[], selectAll: boolean) => void
  disabled?: boolean
}

export function PermissionCategoryGroup({
  category,
  permissions,
  selectedPermissions,
  onTogglePermission,
  onToggleCategory,
  disabled = false,
}: PermissionCategoryGroupProps) {
  const [open, setOpen] = useState(false)

  const selectedCount = permissions.filter((p) => selectedPermissions.has(p.name)).length
  const totalCount = permissions.length
  const allSelected = selectedCount === totalCount
  const someSelected = selectedCount > 0 && selectedCount < totalCount

  const handleCategoryToggle = () => {
    const permissionNames = permissions.map((p) => p.name)
    onToggleCategory(permissionNames, !allSelected)
  }

  return (
    <Collapsible open={open} onOpenChange={setOpen}>
      <CollapsibleTrigger
        className="flex w-full items-center gap-3 rounded-md px-3 py-2 text-sm hover:bg-muted/50 transition-colors"
      >
        <Checkbox
          checked={allSelected ? true : someSelected ? 'indeterminate' : false}
          onCheckedChange={() => handleCategoryToggle()}
          onClick={(e) => e.stopPropagation()}
          disabled={disabled}
        />
        <span className="font-medium flex-1 text-left">{category.label}</span>
        <Badge variant="secondary" className="text-xs">
          {selectedCount}/{totalCount}
        </Badge>
        <ChevronRight
          className={`h-4 w-4 transition-transform duration-200 ${open ? 'rotate-90' : ''}`}
        />
      </CollapsibleTrigger>
      <CollapsibleContent>
        <div className="ml-6 space-y-1 py-1">
          {permissions.map((permission) => (
            <label
              key={permission.id}
              className="flex items-start gap-3 rounded-md px-3 py-2 text-sm hover:bg-muted/50 transition-colors cursor-pointer"
            >
              <Checkbox
                checked={selectedPermissions.has(permission.name)}
                onCheckedChange={() => onTogglePermission(permission.name)}
                disabled={disabled}
                className="mt-0.5"
              />
              <div className="flex-1">
                <div className="font-mono text-xs">{permission.name}</div>
                <div className="text-muted-foreground text-xs mt-0.5">{permission.description}</div>
              </div>
            </label>
          ))}
        </div>
      </CollapsibleContent>
    </Collapsible>
  )
}
