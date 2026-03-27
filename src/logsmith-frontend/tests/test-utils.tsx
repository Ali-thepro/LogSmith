import type { ReactElement, ReactNode } from 'react'
import { render, type RenderOptions } from '@testing-library/react'
import { Provider } from 'react-redux'
import { BrowserRouter } from 'react-router-dom'
import { configureStore } from '@reduxjs/toolkit'
import type { IAuthContext } from 'react-oauth2-code-pkce'
import { AuthContext } from 'react-oauth2-code-pkce'
import { CommandPaletteProvider } from '@/components/command-palette/CommandPaletteContext'
import userReducer, { type UserState } from '@/store/slices/userSlice'
import tenantReducer, { type TenantState } from '@/store/slices/tenantSlice'
import rbacReducer, { type RbacState } from '@/store/slices/rbacSlice'
import { vi } from 'vitest'

// eslint-disable react-refresh/only-export-components

// Mock token for testing
export const mockToken = 'mock-jwt-token'

// Default auth context values for testing
export const defaultAuthContext: IAuthContext = {
  token: mockToken,
  tokenData: {
    sub: 'user-123',
    email: 'test@example.com',
    preferred_username: 'testuser',
    exp: Math.floor(Date.now() / 1000) + 3600,
    iat: Math.floor(Date.now() / 1000),
    iss: 'http://localhost:8180/realms/logsmith',
  },
  idToken: 'mock-id-token',
  idTokenData: undefined,
  login: vi.fn(),
  logIn: vi.fn(),
  logOut: vi.fn(),
  refreshAccessToken: vi.fn(),
  error: null,
  loginInProgress: false,
}

// Preloaded state type
export interface PreloadedState {
  user?: Partial<UserState>
  tenant?: Partial<TenantState>
  rbac?: Partial<RbacState>
}

// Create a test store
export function setupStore(preloadedState?: PreloadedState) {
  return configureStore({
    reducer: {
      user: userReducer,
      tenant: tenantReducer,
      rbac: rbacReducer,
    },
    preloadedState: preloadedState as {
      user: UserState
      tenant: TenantState
      rbac: RbacState
    },
  })
}

type AppStore = ReturnType<typeof setupStore>
export type RootState = ReturnType<AppStore['getState']>

interface ExtendedRenderOptions extends Omit<RenderOptions, 'queries'> {
  preloadedState?: PreloadedState
  store?: AppStore
  authContext?: Partial<IAuthContext>
}

export function renderWithProviders(
  ui: ReactElement,
  {
    preloadedState,
    store = setupStore(preloadedState),
    authContext = {},
    ...renderOptions
  }: ExtendedRenderOptions = {}
) {
  const mergedAuthContext: IAuthContext = {
    ...defaultAuthContext,
    ...authContext,
  }

  function Wrapper({ children }: { children: ReactNode }) {
    return (
      <Provider store={store}>
        <AuthContext value={mergedAuthContext}>
          <BrowserRouter>
            <CommandPaletteProvider>
              {children}
            </CommandPaletteProvider>
          </BrowserRouter>
        </AuthContext>
      </Provider>
    )
  }

  return {
    store,
    ...render(ui, { wrapper: Wrapper, ...renderOptions }),
  }
}

export * from '@testing-library/react'
export { renderWithProviders as render }
