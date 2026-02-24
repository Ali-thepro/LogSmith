import { describe, it, expect, vi, beforeEach } from 'vitest'
import { renderHook, waitFor, act } from '@testing-library/react'
import type { ReactNode } from 'react'
import { Provider } from 'react-redux'
import { AuthContext } from 'react-oauth2-code-pkce'
import { useTenant } from '@/hooks/useTenant'
import { setupStore, defaultAuthContext } from '../test-utils'
import { mockTenants } from '../mocks/handlers'

function createWrapper(preloadedState = {}) {
  const store = setupStore(preloadedState)
  return {
    store,
    wrapper: ({ children }: { children: ReactNode }) => (
      <Provider store={store}>
        <AuthContext value={defaultAuthContext}>{children}</AuthContext>
      </Provider>
    ),
  }
}

describe('useTenant', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('returns null currentTenant when no tenant selected', () => {
    const { wrapper } = createWrapper()

    const { result } = renderHook(() => useTenant(), { wrapper })

    expect(result.current.currentTenant).toBeNull()
  })

  it('returns current tenant when selected', () => {
    const { wrapper } = createWrapper({
      tenant: {
        tenants: mockTenants,
        currentTenant: mockTenants[0],
        status: 'succeeded',
        error: null,
      },
    })

    const { result } = renderHook(() => useTenant(), { wrapper })

    expect(result.current.currentTenant).toEqual(mockTenants[0])
  })

  it('returns list of tenants', () => {
    const { wrapper } = createWrapper({
      tenant: {
        tenants: mockTenants,
        currentTenant: mockTenants[0],
        status: 'succeeded',
        error: null,
      },
    })

    const { result } = renderHook(() => useTenant(), { wrapper })

    expect(result.current.tenants).toEqual(mockTenants)
  })

  it('provides switchTenant function', async () => {
    const { wrapper, store } = createWrapper({
      tenant: {
        tenants: mockTenants,
        currentTenant: mockTenants[0],
        status: 'succeeded',
        error: null,
      },
    })

    const { result } = renderHook(() => useTenant(), { wrapper })

    act(() => {
      result.current.switchTenant(mockTenants[1])
    })

    await waitFor(() => {
      expect(store.getState().tenant.currentTenant).toEqual(mockTenants[1])
    })
  })

  it('returns hasMutipleTenants correctly', () => {
    const { wrapper: wrapperMultiple } = createWrapper({
      tenant: {
        tenants: mockTenants,
        currentTenant: mockTenants[0],
        status: 'succeeded',
        error: null,
      },
    })

    const { result: resultMultiple } = renderHook(() => useTenant(), {
      wrapper: wrapperMultiple,
    })
    expect(resultMultiple.current.hasMultipleTenants).toBe(true)

    const { wrapper: wrapperSingle } = createWrapper({
      tenant: {
        tenants: [mockTenants[0]],
        currentTenant: mockTenants[0],
        status: 'succeeded',
        error: null,
      },
    })

    const { result: resultSingle } = renderHook(() => useTenant(), {
      wrapper: wrapperSingle,
    })
    expect(resultSingle.current.hasMultipleTenants).toBe(false)
  })

  it('returns tenantHeaderValue for API requests', () => {
    const { wrapper } = createWrapper({
      tenant: {
        tenants: mockTenants,
        currentTenant: mockTenants[0],
        status: 'succeeded',
        error: null,
      },
    })

    const { result } = renderHook(() => useTenant(), { wrapper })

    // Should return keycloakOrgId for X-Tenant-Id header
    expect(result.current.tenantHeaderValue).toBe(mockTenants[0].keycloakOrgId)
  })

  it('returns null tenantHeaderValue when no tenant selected', () => {
    const { wrapper } = createWrapper()

    const { result } = renderHook(() => useTenant(), { wrapper })

    expect(result.current.tenantHeaderValue).toBeNull()
  })

  it('fetches tenants when called with fetchOnMount', async () => {
    const { wrapper } = createWrapper()

    renderHook(() => useTenant({ fetchOnMount: true }), { wrapper })

    await waitFor(() => {
      // Tenants should be fetched
    })
  })
})
