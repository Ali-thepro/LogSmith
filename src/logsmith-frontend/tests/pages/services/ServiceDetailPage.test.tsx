import { describe, it, expect } from 'vitest'
import { screen, waitFor, render } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { Provider } from 'react-redux'
import { AuthContext } from 'react-oauth2-code-pkce'
import { CommandPaletteProvider } from '@/components/command-palette/CommandPaletteContext'
import { setupStore, defaultAuthContext, type PreloadedState } from '../../test-utils'
import { ServiceDetailPage } from '@/pages/services/ServiceDetailPage'
import {
  mockTenants,
  mockParserProfile,
} from '../../mocks/handlers'
import { server } from '../../mocks/server'
import { http, HttpResponse } from 'msw'

const defaultState: PreloadedState = {
  user: {
    data: null,
    status: 'idle' as const,
    error: null,
  },
  tenant: {
    tenants: mockTenants,
    currentTenant: mockTenants[0],
    status: 'succeeded' as const,
    error: null,
  },
}

/**
 * Renders ServiceDetailPage within a MemoryRouter that provides
 * the :serviceId route param, along with all required providers.
 */
function renderServiceDetailPage(
  serviceId: string,
  preloadedState: PreloadedState = defaultState,
) {
  const store = setupStore(preloadedState)

  return {
    store,
    ...render(
      <Provider store={store}>
        <AuthContext value={defaultAuthContext}>
          <MemoryRouter initialEntries={[`/services/${serviceId}`]}>
            <CommandPaletteProvider>
              <Routes>
                <Route path="/services/:serviceId" element={<ServiceDetailPage />} />
              </Routes>
            </CommandPaletteProvider>
          </MemoryRouter>
        </AuthContext>
      </Provider>,
    ),
  }
}

describe('ServiceDetailPage', () => {
  it('renders loading skeleton initially', () => {
    server.use(
      http.get('/api/services/:id', async () => {
        await new Promise(() => {})
        return HttpResponse.json({})
      }),
      http.get('/api/ingestion-keys/service/:serviceId', async () => {
        await new Promise(() => {})
        return HttpResponse.json([])
      }),
    )

    renderServiceDetailPage('svc-1')

    // Skeleton elements use animate-pulse class
    const skeletons = document.querySelectorAll('.animate-pulse')
    expect(skeletons.length).toBeGreaterThan(0)

    // Service name should not be visible during loading
    expect(screen.queryByText('nginx-proxy')).not.toBeInTheDocument()
  })

  it('shows service name and description', async () => {
    renderServiceDetailPage('svc-1')

    await waitFor(() => {
      expect(screen.getAllByText('nginx-proxy').length).toBeGreaterThanOrEqual(1)
    })

    expect(screen.getByText('Nginx reverse proxy access logs')).toBeInTheDocument()
  })

  it('shows parser profile section with format badge and version', async () => {
    renderServiceDetailPage('svc-1')

    await waitFor(() => {
      expect(screen.getByText('Parser Profile')).toBeInTheDocument()
    })

    await waitFor(() => {
      expect(screen.getByText('GROK')).toBeInTheDocument()
    })

    expect(screen.getByText(`v${mockParserProfile.version}`)).toBeInTheDocument()
    expect(screen.getByText(mockParserProfile.name)).toBeInTheDocument()
  })

  it('shows "Configure Parser" button when no parser profile', async () => {
    renderServiceDetailPage('svc-2')

    await waitFor(() => {
      expect(screen.getAllByText('payment-api').length).toBeGreaterThanOrEqual(1)
    })

    expect(
      screen.getByText('No parser configured yet. Set up a parser to transform raw logs into structured data.')
    ).toBeInTheDocument()

    const configureLinks = screen.getAllByText('Configure Parser')
    expect(configureLinks.length).toBeGreaterThanOrEqual(1)
  })

  it('shows ingestion keys list', async () => {
    renderServiceDetailPage('svc-1')

    await waitFor(() => {
      expect(screen.getByText('Ingestion Keys')).toBeInTheDocument()
    })

    await waitFor(() => {
      expect(screen.getByText('production')).toBeInTheDocument()
      expect(screen.getByText('staging')).toBeInTheDocument()
    })
  })

  it('shows key prefix when key is null (M1 fix)', async () => {
    server.use(
      http.get('/api/ingestion-keys/service/:serviceId', () => {
        return HttpResponse.json([
          {
            id: 'ik-null-1',
            serviceId: 'svc-1',
            name: 'prod-key',
            key: null,
            keyPrefix: 'lsk_abcd',
            createdAt: '2026-01-10T10:00:00Z',
            lastUsedAt: null,
          },
        ])
      }),
    )

    renderServiceDetailPage('svc-1')

    await waitFor(() => {
      expect(screen.getByText('prod-key')).toBeInTheDocument()
    })

    expect(screen.getByText('lsk_abcd...')).toBeInTheDocument()
  })

  it('shows curl example with key prefix when key is null', async () => {
    server.use(
      http.get('/api/ingestion-keys/service/:serviceId', () => {
        return HttpResponse.json([
          {
            id: 'ik-null-2',
            serviceId: 'svc-1',
            name: 'staging-key',
            key: null,
            keyPrefix: 'lsk_wxyz',
            createdAt: '2026-01-10T10:00:00Z',
            lastUsedAt: null,
          },
        ])
      }),
    )

    renderServiceDetailPage('svc-1')

    await waitFor(() => {
      expect(screen.getByText('Ingestion Instructions')).toBeInTheDocument()
    })

    await waitFor(() => {
      const curlElement = screen.getByText(/X-Ingestion-Key/)
      expect(curlElement).toBeInTheDocument()
      expect(curlElement.textContent).toContain('lsk_wxyz...')
    })
  })

  it('shows "no ingestion keys" message when empty', async () => {
    server.use(
      http.get('/api/ingestion-keys/service/:serviceId', () => {
        return HttpResponse.json([])
      }),
    )

    renderServiceDetailPage('svc-2')

    await waitFor(() => {
      expect(
        screen.getByText('No ingestion keys yet. Create one to start sending logs.')
      ).toBeInTheDocument()
    })
  })

  it('shows "Add Key" button', async () => {
    renderServiceDetailPage('svc-1')

    await waitFor(() => {
      expect(screen.getByText('Add Key')).toBeInTheDocument()
    })
  })
})
