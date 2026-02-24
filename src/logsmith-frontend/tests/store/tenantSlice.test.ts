import { describe, it, expect, vi, beforeEach } from 'vitest'
import tenantReducer, {
  setCurrentTenant,
  setTenants,
  clearTenants,
  fetchUserTenants,
  type TenantState,
} from '@/store/slices/tenantSlice'
import { configureStore } from '@reduxjs/toolkit'
import { server } from '../mocks/server'
import { http, HttpResponse } from 'msw'
import { mockTenants } from '../mocks/handlers'

describe('tenantSlice', () => {
  const initialState: TenantState = {
    tenants: [],
    currentTenant: null,
    status: 'idle',
    error: null,
  }

  describe('reducers', () => {
    it('should handle initial state', () => {
      expect(tenantReducer(undefined, { type: 'unknown' })).toEqual(initialState)
    })

    it('should handle setCurrentTenant', () => {
      const tenant = mockTenants[0]
      const actual = tenantReducer(initialState, setCurrentTenant(tenant))
      expect(actual.currentTenant).toEqual(tenant)
    })

    it('should handle setTenants', () => {
      const actual = tenantReducer(initialState, setTenants(mockTenants))
      expect(actual.tenants).toEqual(mockTenants)
      expect(actual.status).toBe('succeeded')
    })

    it('should handle clearTenants', () => {
      const stateWithTenants: TenantState = {
        tenants: mockTenants,
        currentTenant: mockTenants[0],
        status: 'succeeded',
        error: null,
      }
      const actual = tenantReducer(stateWithTenants, clearTenants())
      expect(actual).toEqual(initialState)
    })
  })

  describe('async thunks', () => {
    beforeEach(() => {
      vi.clearAllMocks()
    })

    it('should fetch user tenants successfully', async () => {
      const store = configureStore({
        reducer: { tenant: tenantReducer },
      })

      await store.dispatch(fetchUserTenants())

      const state = store.getState().tenant
      expect(state.tenants).toEqual(mockTenants)
      expect(state.status).toBe('succeeded')
      expect(state.error).toBeNull()
    })

    it('should auto-select first tenant when none selected', async () => {
      const store = configureStore({
        reducer: { tenant: tenantReducer },
      })

      await store.dispatch(fetchUserTenants())

      const state = store.getState().tenant
      expect(state.currentTenant).toEqual(mockTenants[0])
    })

    it('should preserve current tenant if already selected', async () => {
      const store = configureStore({
        reducer: { tenant: tenantReducer },
        preloadedState: {
          tenant: {
            ...initialState,
            currentTenant: mockTenants[1],
          },
        },
      })

      await store.dispatch(fetchUserTenants())

      const state = store.getState().tenant
      expect(state.currentTenant).toEqual(mockTenants[1])
    })

    it('should handle fetch tenants error', async () => {
      server.use(
        http.get('/api/users/me/tenants', () => {
          return new HttpResponse(null, { status: 500 })
        })
      )

      const store = configureStore({
        reducer: { tenant: tenantReducer },
      })

      await store.dispatch(fetchUserTenants())

      const state = store.getState().tenant
      expect(state.status).toBe('failed')
      expect(state.error).toBeTruthy()
    })

    it('should set status to loading while fetching', async () => {
      const store = configureStore({
        reducer: { tenant: tenantReducer },
      })

      const promise = store.dispatch(fetchUserTenants())

      // Check loading state before promise resolves
      expect(store.getState().tenant.status).toBe('loading')

      await promise
    })
  })
})
