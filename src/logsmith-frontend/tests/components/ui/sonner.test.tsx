import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import { toast } from 'sonner'
import { Toaster } from '@/components/ui/sonner'

vi.mock('@/hooks/useTheme', () => ({
  useTheme: () => ({ theme: 'light', isDark: false, setTheme: vi.fn(), resolvedAppearance: 'light' }),
}))

describe('Toaster', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders without crashing', () => {
    const { container } = render(<Toaster />)
    expect(container).toBeTruthy()
  })

  it('displays a success toast', async () => {
    render(<Toaster />)

    toast.success('Operation successful')

    await waitFor(() => {
      expect(screen.getByText('Operation successful')).toBeInTheDocument()
    })
  })

  it('displays an error toast', async () => {
    render(<Toaster />)

    toast.error('Something went wrong')

    await waitFor(() => {
      expect(screen.getByText('Something went wrong')).toBeInTheDocument()
    })
  })

  it('displays an info toast', async () => {
    render(<Toaster />)

    toast.info('Heads up')

    await waitFor(() => {
      expect(screen.getByText('Heads up')).toBeInTheDocument()
    })
  })

  it('can show multiple toasts', async () => {
    render(<Toaster />)

    toast.success('First')
    toast.error('Second')

    await waitFor(() => {
      expect(screen.getByText('First')).toBeInTheDocument()
      expect(screen.getByText('Second')).toBeInTheDocument()
    })
  })
})
