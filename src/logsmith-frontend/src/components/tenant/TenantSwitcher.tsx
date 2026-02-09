import { useState, useMemo, useEffect } from 'react'
import { Plus } from 'lucide-react'
import { useTenant } from '@/hooks/useTenant'
import { useGlobalShortcut } from '@/hooks/useGlobalShortcut'
import { VirtualizedCombobox } from '@/components/ui/virtualized-combobox'
import { useSidebar } from '@/components/ui/sidebar'
import { CreateTenantModal } from '@/components/tenant/CreateTenantModal'
import { formatShortcut } from '@/lib/platform'
import type { Tenant } from '@/types'

const TENANT_SWITCHER_SHORTCUT = 'q'

export interface TenantSwitcherProps {
  allowCreate?: boolean
}

export function TenantSwitcher({ allowCreate = true }: TenantSwitcherProps) {
  const { tenants, currentTenant, hasMultipleTenants, switchTenant } =
    useTenant()

  const { isMobile, openMobile } = useSidebar()
  const [createModalOpen, setCreateModalOpen] = useState(false)
  const [comboboxOpen, setComboboxOpen] = useState(false)

  useEffect(() => {
    const handleOpenTenantSwitcher = () => {
      if (currentTenant) {
        setComboboxOpen(true)
      }
    }
    window.addEventListener('open-tenant-switcher', handleOpenTenantSwitcher)
    return () => window.removeEventListener('open-tenant-switcher', handleOpenTenantSwitcher)
  }, [currentTenant])

  useGlobalShortcut(
    TENANT_SWITCHER_SHORTCUT,
    () => {
      if (isMobile && openMobile) return
      const hasDialog =
        document.querySelector('[cmdk-dialog]') ||
        document.querySelector('[aria-modal="true"]')
      if (hasDialog) return

      if (currentTenant) {
        setComboboxOpen((prev) => !prev)
      }
    }
  )

  const options = useMemo(
    () => tenants.map((t) => ({ value: t.id, label: t.name })),
    [tenants]
  )

  if (!currentTenant) {
    return null
  }

  if (!hasMultipleTenants && !allowCreate) {
    return (
      <div className="flex items-center text-sm text-muted-foreground">
        {currentTenant.name}
      </div>
    )
  }

  const handleChange = (value: string | null) => {
    if (!value) return
    const tenant = tenants.find((t) => t.id === value)
    if (tenant) {
      switchTenant(tenant)
    }
  }

  const handleTenantCreated = (newTenant: Tenant) => {
    switchTenant(newTenant)
    setCreateModalOpen(false)
  }

  const createOrgFooter = allowCreate ? (
    <div
      role="option"
      aria-selected={false}
      className="relative flex cursor-pointer select-none items-center rounded-sm px-2 py-1.5 text-sm outline-none hover:bg-accent hover:text-accent-foreground"
      onMouseDown={(e) => {
        e.preventDefault()
        setCreateModalOpen(true)
      }}
    >
      <Plus className="mr-2 h-4 w-4" />
      Create Organization
    </div>
  ) : undefined

  return (
    <>
      <VirtualizedCombobox
        options={options}
        value={currentTenant.id}
        onChange={handleChange}
        searchPlaceholder="Search organizations..."
        maxVisible={4}
        className="w-60 h-9 text-sm"
        open={comboboxOpen}
        onOpenChange={setComboboxOpen}
        footer={createOrgFooter}
        shortcutHint={formatShortcut(TENANT_SWITCHER_SHORTCUT.toUpperCase())}
      />

      <CreateTenantModal
        open={createModalOpen}
        onOpenChange={setCreateModalOpen}
        onSuccess={handleTenantCreated}
      />
    </>
  )
}
