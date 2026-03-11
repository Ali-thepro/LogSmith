import { describe, it, expect, vi, beforeEach } from 'vitest'
import { renderHook, waitFor } from '@testing-library/react'
import type { ReactNode } from 'react'
import { Provider } from 'react-redux'
import { AuthContext, type IAuthContext } from 'react-oauth2-code-pkce'
import { useAuth } from '@/hooks/useAuth'
import { setupStore, mockToken, defaultAuthContext } from '../test-utils'
import { server } from '../mocks/server'
import { http, HttpResponse } from 'msw'
import { mockUser } from '../mocks/handlers'

function createWrapper(authContext: IAuthContext = defaultAuthContext) {
  const store = setupStore()
  return function Wrapper({ children }: { children: ReactNode }) {
    return (
      <Provider store={store}>
        <AuthContext value={authContext}>{children}</AuthContext>
      </Provider>
    )
  }
}

describe('useAuth', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('returns isAuthenticated as false when no token', () => {
    const authContext: IAuthContext = {
      ...defaultAuthContext,
      token: '',
    }

    const { result } = renderHook(() => useAuth(), {
      wrapper: createWrapper(authContext),
    })

    expect(result.current.isAuthenticated).toBe(false)
    expect(result.current.token).toBe('')
  })

  it('returns isAuthenticated as true when token exists', () => {
    const { result } = renderHook(() => useAuth(), {
      wrapper: createWrapper(),
    })

    expect(result.current.isAuthenticated).toBe(true)
    expect(result.current.token).toBe(mockToken)
  })

  it('returns tokenData from PKCE context', () => {
    const { result } = renderHook(() => useAuth(), {
      wrapper: createWrapper(),
    })

    expect(result.current.tokenData?.email).toBe('test@example.com')
    expect(result.current.tokenData?.sub).toBe('user-123')
  })

  it('provides logIn function from PKCE context', () => {
    const mockLogIn = vi.fn()
    const authContext: IAuthContext = {
      ...defaultAuthContext,
      logIn: mockLogIn,
    }

    const { result } = renderHook(() => useAuth(), {
      wrapper: createWrapper(authContext),
    })

    result.current.logIn()
    expect(mockLogIn).toHaveBeenCalled()
  })

  it('provides logOut function from PKCE context', async () => {
    const mockLogOut = vi.fn()
    const authContext: IAuthContext = {
      ...defaultAuthContext,
      logOut: mockLogOut,
    }

    const { result } = renderHook(() => useAuth(), {
      wrapper: createWrapper(authContext),
    })

    await result.current.logOut()
    expect(mockLogOut).toHaveBeenCalled()
  })

  it('returns loginInProgress from PKCE context', () => {
    const authContext: IAuthContext = {
      ...defaultAuthContext,
      loginInProgress: true,
    }

    const { result } = renderHook(() => useAuth(), {
      wrapper: createWrapper(authContext),
    })

    expect(result.current.loginInProgress).toBe(true)
  })

  it('returns error from PKCE context', () => {
    const authContext: IAuthContext = {
      ...defaultAuthContext,
      error: 'Auth failed',
    }

    const { result } = renderHook(() => useAuth(), {
      wrapper: createWrapper(authContext),
    })

    expect(result.current.error).toBe('Auth failed')
  })

  it('fetches user when authenticated and user is not loaded', async () => {
    const store = setupStore()
    const wrapper = ({ children }: { children: ReactNode }) => (
      <Provider store={store}>
        <AuthContext value={defaultAuthContext}>{children}</AuthContext>
      </Provider>
    )

    renderHook(() => useAuth(), { wrapper })

    await waitFor(() => {
      const state = store.getState()
      expect(state.user.data).toEqual(mockUser)
    })
  })

  it('does not fetch user when not authenticated', async () => {
    const authContext: IAuthContext = {
      ...defaultAuthContext,
      token: '',
    }
    const store = setupStore()
    const wrapper = ({ children }: { children: ReactNode }) => (
      <Provider store={store}>
        <AuthContext value={authContext}>{children}</AuthContext>
      </Provider>
    )

    renderHook(() => useAuth(), { wrapper })

    // Wait a bit to ensure no fetch happens
    await new Promise((r) => setTimeout(r, 100))

    const state = store.getState()
    expect(state.user.data).toBeNull()
  })

  it('handles fetch user error', async () => {
    server.use(
      http.get('/api/users/me', () => {
        return new HttpResponse(null, { status: 500 })
      })
    )

    const store = setupStore()
    const wrapper = ({ children }: { children: ReactNode }) => (
      <Provider store={store}>
        <AuthContext value={defaultAuthContext}>{children}</AuthContext>
      </Provider>
    )

    renderHook(() => useAuth(), { wrapper })

    await waitFor(() => {
      const state = store.getState()
      expect(state.user.status).toBe('failed')
    })
  })
})
