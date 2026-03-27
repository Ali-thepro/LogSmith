import { useEffect } from 'react'
import { useAppDispatch, useAppSelector } from '@/store'
import {
  setCurrentTenant,
  addTenant,
  fetchUserTenants,
} from '@/store/slices/tenantSlice'
import { fetchUserPermissions } from '@/store/slices/rbacSlice'
import type { Tenant } from '@/types'

interface UseTenantOptions {
  fetchOnMount?: boolean
}

export interface UseTenantReturn {
  tenants: Tenant[]
  currentTenant: Tenant | null
  status: 'idle' | 'loading' | 'succeeded' | 'failed'
  error: string | null

  hasMultipleTenants: boolean
  tenantHeaderValue: string | null

  switchTenant: (tenant: Tenant) => void
  addNewTenant: (tenant: Tenant) => void
  fetchTenants: () => void
}

export function useTenant(options: UseTenantOptions = {}): UseTenantReturn {
  const { fetchOnMount = false } = options

  const dispatch = useAppDispatch()
  const tenants = useAppSelector((state) => state.tenant.tenants)
  const currentTenant = useAppSelector((state) => state.tenant.currentTenant)
  const status = useAppSelector((state) => state.tenant.status)
  const error = useAppSelector((state) => state.tenant.error)

  const hasMultipleTenants = tenants.length > 1
  const tenantHeaderValue = currentTenant?.keycloakOrgId ?? null

  useEffect(() => {
    if (fetchOnMount && status === 'idle') {
      dispatch(fetchUserTenants())
    }
  }, [fetchOnMount, status, dispatch])

  const switchTenant = (tenant: Tenant) => {
    dispatch(setCurrentTenant(tenant))
    dispatch(fetchUserPermissions())
  }

  const addNewTenant = (tenant: Tenant) => {
    dispatch(addTenant(tenant))
    dispatch(setCurrentTenant(tenant))
  }

  const fetchTenants = () => {
    dispatch(fetchUserTenants())
  }

  return {
    tenants,
    currentTenant,
    status,
    error,
    hasMultipleTenants,
    tenantHeaderValue,
    switchTenant,
    addNewTenant,
    fetchTenants,
  }
}
