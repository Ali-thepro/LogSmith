import { describe, it, expect } from 'vitest'
import { screen, render } from '@testing-library/react'
import type { ReactNode } from 'react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { Provider } from 'react-redux'
import { configureStore } from '@reduxjs/toolkit'
import userReducer from '@/store/slices/userSlice'
import tenantReducer from '@/store/slices/tenantSlice'
import rbacReducer, { type RbacState } from '@/store/slices/rbacSlice'
import { PermissionRoute } from '@/components/auth/PermissionRoute'

const baseRbacState: RbacState = {
  permissions: [],
  roles: [],
  roleDetails: [],
  allPermissions: [],
  tenantRoles: [],
  status: 'succeeded',
  allPermissionsStatus: 'idle',
  tenantRolesStatus: 'idle',
  error: null,
  lastRefreshedAt: null,
}

function createStore(rbac: Partial<RbacState> = {}) {
  return configureStore({
    reducer: {
      user: userReducer,
      tenant: tenantReducer,
      rbac: rbacReducer,
    },
    preloadedState: {
      rbac: { ...baseRbacState, ...rbac },
    } as Parameters<typeof configureStore>[0]['preloadedState'],
  })
}

function renderPermissionRoute(
  path: string,
  children: ReactNode,
  rbac: Partial<RbacState> = {}
) {
  const store = createStore(rbac)

  return render(
    <Provider store={store}>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/forbidden" element={<div>Forbidden Page</div>} />
          <Route
            path="*"
            element={
              <PermissionRoute>
                {children}
              </PermissionRoute>
            }
          />
        </Routes>
      </MemoryRouter>
    </Provider>
  )
}

describe('PermissionRoute', () => {
  it('renders children when route has no permission requirement (e.g. /dashboard)', () => {
    renderPermissionRoute('/dashboard', <span>dashboard content</span>, {
      permissions: [],
    })

    expect(screen.getByText('dashboard content')).toBeInTheDocument()
  })

  it('renders children when user has the required permission for the route', () => {
    renderPermissionRoute('/settings/general', <span>general settings</span>, {
      permissions: ['tenant:read'],
    })

    expect(screen.getByText('general settings')).toBeInTheDocument()
  })

  it('redirects to /forbidden when user lacks the required permission for the route', () => {
    renderPermissionRoute('/settings/general', <span>general settings</span>, {
      permissions: [],
    })

    expect(screen.queryByText('general settings')).not.toBeInTheDocument()
    expect(screen.getByText('Forbidden Page')).toBeInTheDocument()
  })

  it('shows loading spinner when rbac status is loading', () => {
    renderPermissionRoute('/settings/general', <span>general settings</span>, {
      status: 'loading',
    })

    expect(screen.queryByText('general settings')).not.toBeInTheDocument()
    expect(screen.queryByText('Forbidden Page')).not.toBeInTheDocument()
    const spinner = document.querySelector('.animate-spin')
    expect(spinner).toBeInTheDocument()
  })
})
