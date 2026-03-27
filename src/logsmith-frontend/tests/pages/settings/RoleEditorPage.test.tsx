import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { Provider } from 'react-redux'
import { AuthContext } from 'react-oauth2-code-pkce'
import { CommandPaletteProvider } from '@/components/command-palette/CommandPaletteContext'
import { RoleEditorPage } from '@/pages/settings/RoleEditorPage'
import { setupStore, defaultAuthContext, type PreloadedState } from '../../test-utils'

function renderEditorPage(preloadedState: PreloadedState, path = '/settings/roles/new') {
  const store = setupStore(preloadedState)
  return render(
    <Provider store={store}>
      <AuthContext value={defaultAuthContext}>
        <MemoryRouter initialEntries={[path]}>
          <CommandPaletteProvider>
            <Routes>
              <Route path="/settings/roles/new" element={<RoleEditorPage />} />
              <Route path="/settings/roles/:roleId/edit" element={<RoleEditorPage />} />
              <Route path="/settings/roles" element={<div>Roles List</div>} />
            </Routes>
          </CommandPaletteProvider>
        </MemoryRouter>
      </AuthContext>
    </Provider>
  )
}

describe('RoleEditorPage', () => {
  const defaultState: PreloadedState = {
    rbac: {
      permissions: ['role:create', 'role:update', 'role:read'],
      roles: ['ADMIN'],
      roleDetails: [],
      allPermissions: [
        { id: 'p1', name: 'tenant:read', description: 'Read tenant', category: 'tenant' },
        { id: 'p2', name: 'log:read', description: 'Read logs', category: 'log' },
      ],
      allPermissionsStatus: 'succeeded',
      tenantRoles: [],
      tenantRolesStatus: 'idle',
      status: 'succeeded',
      error: null,
      lastRefreshedAt: null,
    },
  }

  it('renders breadcrumbs with Settings > Roles > New Role in create mode', () => {
    renderEditorPage(defaultState)

    expect(screen.getByRole('link', { name: 'Settings' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Roles' })).toBeInTheDocument()
    expect(screen.getByText('New Role')).toBeInTheDocument()
  })

  it('renders "Create Role" page title in create mode', () => {
    renderEditorPage(defaultState)

    // PageHeader renders the title; getAllByText handles both the heading and the submit button
    const instances = screen.getAllByText('Create Role')
    expect(instances.length).toBeGreaterThan(0)
  })

  it('renders name and description inputs', () => {
    renderEditorPage(defaultState)

    expect(screen.getByLabelText('Name')).toBeInTheDocument()
    expect(screen.getByLabelText('Description')).toBeInTheDocument()
  })

  it('shows "Create Role" submit button in create mode', () => {
    renderEditorPage(defaultState)

    const buttons = screen.getAllByRole('button', { name: /create role/i })
    expect(buttons.length).toBeGreaterThan(0)
  })

  it('shows "Cancel" button in create mode', () => {
    renderEditorPage(defaultState)

    expect(screen.getByRole('button', { name: /cancel/i })).toBeInTheDocument()
  })

  it('renders Role Details card header', () => {
    renderEditorPage(defaultState)

    expect(screen.getByText('Role Details')).toBeInTheDocument()
  })

  it('renders Permissions card header', () => {
    renderEditorPage(defaultState)

    expect(screen.getByText('Permissions')).toBeInTheDocument()
  })

  it('name input is empty by default in create mode', () => {
    renderEditorPage(defaultState)

    const nameInput = screen.getByLabelText('Name')
    expect(nameInput).toHaveValue('')
  })

  it('renders with allPermissionsStatus loading state as skeleton', () => {
    const loadingState: PreloadedState = {
      ...defaultState,
      rbac: {
        ...defaultState.rbac,
        allPermissionsStatus: 'loading',
      },
    }

    const { container } = renderEditorPage(loadingState)

    const skeletons = container.querySelectorAll('.animate-pulse')
    expect(skeletons.length).toBeGreaterThan(0)
  })
})
