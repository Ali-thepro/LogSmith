import { useEffect } from 'react'
import { useAuthContext } from 'react-oauth2-code-pkce'
import { useAppSelector } from '@/store'
import { registerTokenGetter, registerTenantGetter, registerPostgresTenantGetter } from './client'
import {
  registerLiveTailTokenGetter,
  registerLiveTailTenantGetter,
  registerLiveTailPostgresTenantGetter,
} from './services/live-tail.service'

/**
 * Registers token and tenant getters with the API client.
 * Allows axios interceptors to access the current auth token and tenant
 * without directly depending on React context.
 */
export function AuthBridge() {
  const { token } = useAuthContext()
  const currentTenant = useAppSelector((state) => state.tenant.currentTenant)

  useEffect(() => {
    registerTokenGetter(() => token || null)
    registerLiveTailTokenGetter(() => token || null)
  }, [token])

  useEffect(() => {
    registerTenantGetter(() => currentTenant?.keycloakOrgId ?? null)
    registerLiveTailTenantGetter(() => currentTenant?.keycloakOrgId ?? null)
  }, [currentTenant])

  useEffect(() => {
    registerPostgresTenantGetter(() => currentTenant?.id ?? null)
    registerLiveTailPostgresTenantGetter(() => currentTenant?.id ?? null)
  }, [currentTenant])

  return null
}
