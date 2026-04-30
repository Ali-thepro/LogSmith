import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import type { ReactNode } from 'react'
import { Provider } from 'react-redux'
import { MemoryRouter } from 'react-router-dom'
import { AuthContext, type IAuthContext } from 'react-oauth2-code-pkce'
import App from '@/App'
import { setupStore, defaultAuthContext } from './test-utils'

describe('App routing', () => {
  it('does not redirect away from /register when auth context has an error', () => {
    const store = setupStore()
    const authContext: IAuthContext = {
      ...defaultAuthContext,
      token: '',
      error: 'Authentication failed',
    }

    function Wrapper({ children }: { children: ReactNode }) {
      return (
        <Provider store={store}>
          <AuthContext value={authContext}>
            <MemoryRouter initialEntries={['/register']}>{children}</MemoryRouter>
          </AuthContext>
        </Provider>
      )
    }

    // Render the full app at /register.
    // Prior to the fix, App would navigate('/') on auth errors,
    // causing the Register page to flicker or never render.
    render(<App />, { wrapper: Wrapper })

    expect(screen.getByText(/create an account/i)).toBeInTheDocument()
    expect(screen.queryByText(/log ingestion, simplified/i)).not.toBeInTheDocument()
  })
})
