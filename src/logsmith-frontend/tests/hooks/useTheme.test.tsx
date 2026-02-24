import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { renderHook, act } from '@testing-library/react'
import { useTheme } from '../../src/hooks/useTheme'

describe('useTheme', () => {
  const mockMatchMedia = vi.fn()
  let mockAddEventListener: ReturnType<typeof vi.fn>
  let mockRemoveEventListener: ReturnType<typeof vi.fn>

  beforeEach(() => {
    localStorage.clear()
    document.documentElement.classList.remove('dark')
    mockAddEventListener = vi.fn()
    mockRemoveEventListener = vi.fn()
    window.matchMedia = mockMatchMedia.mockReturnValue({
      matches: false,
      addEventListener: mockAddEventListener,
      removeEventListener: mockRemoveEventListener,
    })
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('should default to system theme', () => {
    const { result } = renderHook(() => useTheme())
    expect(result.current.theme).toBe('system')
  })

  it('should read theme from localStorage', () => {
    localStorage.setItem('theme', 'dark')
    const { result } = renderHook(() => useTheme())
    expect(result.current.theme).toBe('dark')
  })

  it('should ignore invalid theme values from localStorage', () => {
    localStorage.setItem('theme', 'invalid-theme')
    const { result } = renderHook(() => useTheme())
    expect(result.current.theme).toBe('system')
  })

  it('should apply dark class when theme is dark', () => {
    const { result } = renderHook(() => useTheme())

    act(() => {
      result.current.setTheme('dark')
    })

    expect(document.documentElement.classList.contains('dark')).toBe(true)
    expect(localStorage.getItem('theme')).toBe('dark')
  })

  it('should remove dark class when theme is light', () => {
    document.documentElement.classList.add('dark')
    const { result } = renderHook(() => useTheme())

    act(() => {
      result.current.setTheme('light')
    })

    expect(document.documentElement.classList.contains('dark')).toBe(false)
    expect(localStorage.getItem('theme')).toBe('light')
  })

  it('should follow system preference when theme is system and prefers dark', () => {
    mockMatchMedia.mockReturnValue({
      matches: true, // prefers dark
      addEventListener: mockAddEventListener,
      removeEventListener: mockRemoveEventListener,
    })

    const { result } = renderHook(() => useTheme())

    act(() => {
      result.current.setTheme('system')
    })

    expect(document.documentElement.classList.contains('dark')).toBe(true)
  })

  it('should follow system preference when theme is system and prefers light', () => {
    mockMatchMedia.mockReturnValue({
      matches: false, // prefers light
      addEventListener: mockAddEventListener,
      removeEventListener: mockRemoveEventListener,
    })

    const { result } = renderHook(() => useTheme())

    act(() => {
      result.current.setTheme('system')
    })

    expect(document.documentElement.classList.contains('dark')).toBe(false)
  })

  it('should report isDark correctly for dark theme', () => {
    const { result } = renderHook(() => useTheme())

    act(() => {
      result.current.setTheme('dark')
    })

    expect(result.current.isDark).toBe(true)
  })

  it('should report isDark correctly for light theme', () => {
    const { result } = renderHook(() => useTheme())

    act(() => {
      result.current.setTheme('light')
    })

    expect(result.current.isDark).toBe(false)
  })

  it('should report isDark based on system preference when theme is system', () => {
    mockMatchMedia.mockReturnValue({
      matches: true, // prefers dark
      addEventListener: mockAddEventListener,
      removeEventListener: mockRemoveEventListener,
    })

    const { result } = renderHook(() => useTheme())

    act(() => {
      result.current.setTheme('system')
    })

    expect(result.current.isDark).toBe(true)
  })

  it('should add event listener for system preference changes when theme is system', () => {
    renderHook(() => useTheme())

    expect(mockAddEventListener).toHaveBeenCalledWith('change', expect.any(Function))
  })

  it('should remove event listener on unmount', () => {
    const { unmount } = renderHook(() => useTheme())

    unmount()

    expect(mockRemoveEventListener).toHaveBeenCalledWith('change', expect.any(Function))
  })

  it('should respond to system preference changes when theme is system', () => {
    let changeHandler: ((e: { matches: boolean }) => void) | null = null
    mockAddEventListener.mockImplementation((event: string, handler: (e: { matches: boolean }) => void) => {
      if (event === 'change') {
        changeHandler = handler
      }
    })

    mockMatchMedia.mockReturnValue({
      matches: false, // initially prefers light
      addEventListener: mockAddEventListener,
      removeEventListener: mockRemoveEventListener,
    })

    const { result } = renderHook(() => useTheme())

    act(() => {
      result.current.setTheme('system')
    })

    expect(document.documentElement.classList.contains('dark')).toBe(false)

    // Simulate system preference change to dark
    act(() => {
      if (changeHandler) {
        changeHandler({ matches: true })
      }
    })

    expect(document.documentElement.classList.contains('dark')).toBe(true)
    expect(result.current.isDark).toBe(true)
  })

  it('should persist theme to localStorage', () => {
    const { result } = renderHook(() => useTheme())

    act(() => {
      result.current.setTheme('dark')
    })

    expect(localStorage.getItem('theme')).toBe('dark')

    act(() => {
      result.current.setTheme('light')
    })

    expect(localStorage.getItem('theme')).toBe('light')

    act(() => {
      result.current.setTheme('system')
    })

    expect(localStorage.getItem('theme')).toBe('system')
  })

  it('should initialize with dark theme from localStorage and apply dark class', () => {
    localStorage.setItem('theme', 'dark')

    renderHook(() => useTheme())

    expect(document.documentElement.classList.contains('dark')).toBe(true)
  })

  it('should initialize with light theme from localStorage and not apply dark class', () => {
    localStorage.setItem('theme', 'light')
    document.documentElement.classList.add('dark') // start with dark class

    renderHook(() => useTheme())

    expect(document.documentElement.classList.contains('dark')).toBe(false)
  })

  it('should sync theme across multiple instances via custom event', () => {
    const { result: hook1 } = renderHook(() => useTheme())
    const { result: hook2 } = renderHook(() => useTheme())

    // Both start at system
    expect(hook1.current.theme).toBe('system')
    expect(hook2.current.theme).toBe('system')

    // Changing theme in hook1 should update hook2 via custom event
    act(() => {
      hook1.current.setTheme('dark')
    })

    expect(hook2.current.theme).toBe('dark')
    expect(hook2.current.isDark).toBe(true)
  })
})
