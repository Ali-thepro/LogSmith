import { describe, it, expect } from 'vitest'
import { screen } from '@testing-library/react'
import { renderWithProviders } from '../../test-utils'
import { PermissionGate } from '@/components/auth/PermissionGate'

const baseRbacState = {
  permissions: [],
  roles: [],
  roleDetails: [],
  allPermissions: [],
  tenantRoles: [],
  status: 'succeeded' as const,
  allPermissionsStatus: 'idle' as const,
  tenantRolesStatus: 'idle' as const,
  error: null,
  lastRefreshedAt: null,
}

describe('PermissionGate', () => {
  it('renders children when user has the required permission', () => {
    renderWithProviders(
      <PermissionGate permission="service:read">
        <span>protected content</span>
      </PermissionGate>,
      {
        preloadedState: {
          rbac: { ...baseRbacState, permissions: ['service:read'] },
        },
      }
    )

    expect(screen.getByText('protected content')).toBeInTheDocument()
  })

  it('hides children when user lacks the required permission (default behavior=hide)', () => {
    renderWithProviders(
      <PermissionGate permission="service:read">
        <span>protected content</span>
      </PermissionGate>,
      {
        preloadedState: {
          rbac: { ...baseRbacState, permissions: [] },
        },
      }
    )

    expect(screen.queryByText('protected content')).not.toBeInTheDocument()
  })

  it('shows fallback when provided and user lacks permission', () => {
    renderWithProviders(
      <PermissionGate permission="service:read" fallback={<span>no access</span>}>
        <span>protected content</span>
      </PermissionGate>,
      {
        preloadedState: {
          rbac: { ...baseRbacState, permissions: [] },
        },
      }
    )

    expect(screen.queryByText('protected content')).not.toBeInTheDocument()
    expect(screen.getByText('no access')).toBeInTheDocument()
  })

  it('disables children when behavior="disable" and user lacks permission', () => {
    renderWithProviders(
      <PermissionGate permission="service:read" behavior="disable">
        <button>click me</button>
      </PermissionGate>,
      {
        preloadedState: {
          rbac: { ...baseRbacState, permissions: [] },
        },
      }
    )

    const fieldset = screen.getByRole('group')
    expect(fieldset).toBeInTheDocument()
    expect(fieldset).toBeDisabled()
    expect(fieldset).toHaveAttribute('aria-disabled', 'true')
    expect(screen.getByRole('button', { name: 'click me' })).toBeInTheDocument()
  })

  it('works with permissions array and requireAll=false (any match grants access)', () => {
    renderWithProviders(
      <PermissionGate permissions={['service:read', 'log:read']} requireAll={false}>
        <span>any match content</span>
      </PermissionGate>,
      {
        preloadedState: {
          rbac: { ...baseRbacState, permissions: ['log:read'] },
        },
      }
    )

    expect(screen.getByText('any match content')).toBeInTheDocument()
  })

  it('hides children with permissions array and requireAll=false when none match', () => {
    renderWithProviders(
      <PermissionGate permissions={['service:read', 'log:read']} requireAll={false}>
        <span>any match content</span>
      </PermissionGate>,
      {
        preloadedState: {
          rbac: { ...baseRbacState, permissions: ['role:read'] },
        },
      }
    )

    expect(screen.queryByText('any match content')).not.toBeInTheDocument()
  })

  it('renders children with permissions array and requireAll=true when all match', () => {
    renderWithProviders(
      <PermissionGate permissions={['service:read', 'log:read']} requireAll={true}>
        <span>all match content</span>
      </PermissionGate>,
      {
        preloadedState: {
          rbac: { ...baseRbacState, permissions: ['service:read', 'log:read', 'role:read'] },
        },
      }
    )

    expect(screen.getByText('all match content')).toBeInTheDocument()
  })

  it('hides children with permissions array and requireAll=true when any is missing', () => {
    renderWithProviders(
      <PermissionGate permissions={['service:read', 'log:read']} requireAll={true}>
        <span>all match content</span>
      </PermissionGate>,
      {
        preloadedState: {
          rbac: { ...baseRbacState, permissions: ['service:read'] },
        },
      }
    )

    expect(screen.queryByText('all match content')).not.toBeInTheDocument()
  })

  it('renders children when neither permission nor permissions prop is specified', () => {
    renderWithProviders(
      <PermissionGate>
        <span>always visible</span>
      </PermissionGate>,
      {
        preloadedState: {
          rbac: { ...baseRbacState, permissions: [] },
        },
      }
    )

    expect(screen.getByText('always visible')).toBeInTheDocument()
  })
})
