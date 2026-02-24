import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { ThemeToggle } from '../../../src/components/ui/theme-toggle'

// Mock useTheme hook
const mockSetTheme = vi.fn()
vi.mock('../../../src/hooks/useTheme', () => ({
  useTheme: vi.fn(() => ({
    theme: 'system',
    setTheme: mockSetTheme,
    isDark: false,
  })),
}))

// Import the mocked module so we can change its return value
import { useTheme } from '../../../src/hooks/useTheme'
const mockedUseTheme = vi.mocked(useTheme)

describe('ThemeToggle', () => {
  let mockAddEventListener: ReturnType<typeof vi.fn>
  let mockRemoveEventListener: ReturnType<typeof vi.fn>

  beforeEach(() => {
    vi.clearAllMocks()
    mockAddEventListener = vi.fn()
    mockRemoveEventListener = vi.fn()
    window.matchMedia = vi.fn().mockReturnValue({
      matches: false,
      addEventListener: mockAddEventListener,
      removeEventListener: mockRemoveEventListener,
    })
    mockedUseTheme.mockReturnValue({
      theme: 'system',
      setTheme: mockSetTheme,
      isDark: false,
    })
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('renders toggle button', () => {
    render(<ThemeToggle />)

    const button = screen.getByRole('button', { name: /toggle theme/i })
    expect(button).toBeInTheDocument()
  })

  it('shows sun icon when in light mode', () => {
    mockedUseTheme.mockReturnValue({
      theme: 'light',
      setTheme: mockSetTheme,
      isDark: false,
    })

    render(<ThemeToggle />)

    const button = screen.getByRole('button', { name: /toggle theme/i })
    expect(button).toBeInTheDocument()
    // The sun icon should be visible (not rotated/hidden)
    expect(button.querySelector('[data-testid="sun-icon"]')).toBeInTheDocument()
  })

  it('shows moon icon when in dark mode', () => {
    mockedUseTheme.mockReturnValue({
      theme: 'dark',
      setTheme: mockSetTheme,
      isDark: true,
    })

    render(<ThemeToggle />)

    const button = screen.getByRole('button', { name: /toggle theme/i })
    expect(button).toBeInTheDocument()
    // The moon icon should be visible
    expect(button.querySelector('[data-testid="moon-icon"]')).toBeInTheDocument()
  })

  it('opens dropdown menu when button is clicked', async () => {
    const user = userEvent.setup()

    render(<ThemeToggle />)

    const button = screen.getByRole('button', { name: /toggle theme/i })
    await user.click(button)

    await waitFor(() => {
      expect(screen.getByRole('menuitem', { name: /light/i })).toBeInTheDocument()
      expect(screen.getByRole('menuitem', { name: /dark/i })).toBeInTheDocument()
      expect(screen.getByRole('menuitem', { name: /system/i })).toBeInTheDocument()
    })
  })

  it('calls setTheme with "light" when Light option is clicked', async () => {
    const user = userEvent.setup()

    render(<ThemeToggle />)

    const button = screen.getByRole('button', { name: /toggle theme/i })
    await user.click(button)

    const lightOption = await screen.findByRole('menuitem', { name: /light/i })
    await user.click(lightOption)

    expect(mockSetTheme).toHaveBeenCalledWith('light')
  })

  it('calls setTheme with "dark" when Dark option is clicked', async () => {
    const user = userEvent.setup()

    render(<ThemeToggle />)

    const button = screen.getByRole('button', { name: /toggle theme/i })
    await user.click(button)

    const darkOption = await screen.findByRole('menuitem', { name: /dark/i })
    await user.click(darkOption)

    expect(mockSetTheme).toHaveBeenCalledWith('dark')
  })

  it('calls setTheme with "system" when System option is clicked', async () => {
    const user = userEvent.setup()

    render(<ThemeToggle />)

    const button = screen.getByRole('button', { name: /toggle theme/i })
    await user.click(button)

    const systemOption = await screen.findByRole('menuitem', { name: /system/i })
    await user.click(systemOption)

    expect(mockSetTheme).toHaveBeenCalledWith('system')
  })

  it('shows check mark on currently selected theme', async () => {
    mockedUseTheme.mockReturnValue({
      theme: 'dark',
      setTheme: mockSetTheme,
      isDark: true,
    })

    const user = userEvent.setup()

    render(<ThemeToggle />)

    const button = screen.getByRole('button', { name: /toggle theme/i })
    await user.click(button)

    const darkOption = await screen.findByRole('menuitem', { name: /dark/i })
    // Check that the dark option has a check indicator
    expect(darkOption.querySelector('[data-testid="check-icon"]')).toBeInTheDocument()
  })

  it('displays icon for each theme option in dropdown', async () => {
    const user = userEvent.setup()

    render(<ThemeToggle />)

    const button = screen.getByRole('button', { name: /toggle theme/i })
    await user.click(button)

    await waitFor(() => {
      const lightOption = screen.getByRole('menuitem', { name: /light/i })
      const darkOption = screen.getByRole('menuitem', { name: /dark/i })
      const systemOption = screen.getByRole('menuitem', { name: /system/i })

      expect(lightOption.querySelector('[data-testid="sun-icon"]')).toBeInTheDocument()
      expect(darkOption.querySelector('[data-testid="moon-icon"]')).toBeInTheDocument()
      expect(systemOption.querySelector('[data-testid="monitor-icon"]')).toBeInTheDocument()
    })
  })

  it('applies correct styling to button', () => {
    render(<ThemeToggle />)

    const button = screen.getByRole('button', { name: /toggle theme/i })
    // Button should have ghost variant styling (from the button component)
    expect(button).toHaveClass('size-9')
  })
})
