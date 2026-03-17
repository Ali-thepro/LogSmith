import { useMemo } from 'react'
import { VirtualizedCombobox } from '@/components/ui/virtualized-combobox'
import type { RoleResponse } from '@/types'

interface RoleAssignmentSelectProps {
  roles: RoleResponse[]
  excludeRoleIds?: string[]
  onSelect: (roleId: string) => void
}

export function RoleAssignmentSelect({
  roles,
  excludeRoleIds = [],
  onSelect,
}: RoleAssignmentSelectProps) {
  const excludeSet = useMemo(() => new Set(excludeRoleIds), [excludeRoleIds])

  const options = useMemo(
    () =>
      roles
        .filter((r) => !excludeSet.has(r.id))
        .map((r) => ({ value: r.id, label: r.name })),
    [roles, excludeSet]
  )

  if (options.length === 0) {
    return (
      <p className="text-sm text-muted-foreground">No additional roles available to assign.</p>
    )
  }

  return (
    <VirtualizedCombobox
      options={options}
      searchPlaceholder="Search roles..."
      onChange={onSelect}
    />
  )
}
