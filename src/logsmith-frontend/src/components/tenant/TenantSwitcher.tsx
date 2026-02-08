import { useState, useMemo, useEffect } from 'react'
import { Plus } from 'lucide-react'
import { useTenant } from '@/hooks/useTenant'
import { useGlobalShortcut } from '@/hooks/useGlobalShortcut'
import {
  Combobox,
  ComboboxTrigger,
  ComboboxContent,
  ComboboxInput,
  ComboboxList,
  ComboboxItem,
  ComboboxEmpty,
} from '@/components/ui/combobox'
import { useSidebar } from '@/components/ui/sidebar'
import { CreateTenantModal } from '@/components/tenant/CreateTenantModal'
import type { Tenant } from '@/types'

const TENANT_SWITCHER_SHORTCUT = 'q'

export interface TenantSwitcherProps {
  allowCreate?: boolean
}

export function TenantSwitcher({ allowCreate = true }: TenantSwitcherProps) {
  const { tenants, currentTenant, hasMultipleTenants, switchTenant, addNewTenant } =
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
    addNewTenant(newTenant)
    setCreateModalOpen(false)
  }

  return (
    <>
      <Combobox
        options={options}
        value={currentTenant.id}
        onChange={handleChange}
        placeholder="Select organization"
        searchPlaceholder="Search organizations..."
        emptyMessage="No organizations found"
        aria-label="Switch organization"
        className="w-56"
        open={comboboxOpen}
        onOpenChange={setComboboxOpen}
      >
        <ComboboxTrigger className="w-56 h-9 text-sm" aria-label="Switch organization">
          <span className="truncate">{currentTenant.name}</span>
          <span className="ml-auto opacity-50">
            <svg width="15" height="15" viewBox="0 0 15 15" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M4.93179 5.43179C4.75605 5.60753 4.75605 5.89245 4.93179 6.06819C5.10753 6.24392 5.39245 6.24392 5.56819 6.06819L7.49999 4.13638L9.43179 6.06819C9.60753 6.24392 9.89245 6.24392 10.0682 6.06819C10.2439 5.89245 10.2439 5.60753 10.0682 5.43179L7.81819 3.18179C7.64245 3.00605 7.35753 3.00605 7.18179 3.18179L4.93179 5.43179ZM10.0682 9.56819C10.2439 9.39245 10.2439 9.10753 10.0682 8.93179C9.89245 8.75606 9.60753 8.75606 9.43179 8.93179L7.49999 10.8636L5.56819 8.93179C5.39245 8.75606 5.10753 8.75606 4.93179 8.93179C4.75605 9.10753 4.75605 9.39245 4.93179 9.56819L7.18179 11.8182C7.35753 11.9939 7.64245 11.9939 7.81819 11.8182L10.0682 9.56819Z" fill="currentColor" fillRule="evenodd" clipRule="evenodd" />
            </svg>
          </span>
        </ComboboxTrigger>
        <ComboboxContent>
          <ComboboxInput placeholder="Search organizations..." />
          <ComboboxList>
            <ComboboxEmpty>No organizations found</ComboboxEmpty>
            {options.map((option) => (
              <ComboboxItem key={option.value} value={option.value}>
                {option.label}
              </ComboboxItem>
            ))}
            {allowCreate && (
              <>
                {options.length > 0 && (
                  <div className="my-1 h-px bg-border" role="separator" />
                )}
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
              </>
            )}
          </ComboboxList>
        </ComboboxContent>
      </Combobox>

      <CreateTenantModal
        open={createModalOpen}
        onOpenChange={setCreateModalOpen}
        onSuccess={handleTenantCreated}
      />
    </>
  )
}
