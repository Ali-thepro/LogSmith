import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { LogLevelBadge } from '@/components/logs/log-display/LogLevelBadge'

describe('LogLevelBadge', () => {
  it('renders the level text in uppercase', () => {
    render(<LogLevelBadge level="error" />)
    expect(screen.getByText('ERROR')).toBeInTheDocument()
  })

  it('renders UNKNOWN for null level', () => {
    render(<LogLevelBadge level={null} />)
    expect(screen.getByText('UNKNOWN')).toBeInTheDocument()
  })

  it('applies correct background color for ERROR', () => {
    const { container } = render(<LogLevelBadge level="ERROR" />)
    const badge = container.querySelector('[data-slot="badge"]')
    expect(badge).toHaveStyle({ backgroundColor: '#f85149' })
  })

  it('applies correct background color for WARN', () => {
    const { container } = render(<LogLevelBadge level="WARN" />)
    const badge = container.querySelector('[data-slot="badge"]')
    expect(badge).toHaveStyle({ backgroundColor: '#d29922' })
  })

  it('applies correct background color for INFO', () => {
    const { container } = render(<LogLevelBadge level="INFO" />)
    const badge = container.querySelector('[data-slot="badge"]')
    expect(badge).toHaveStyle({ backgroundColor: '#3fb950' })
  })

  it('applies correct background color for DEBUG', () => {
    const { container } = render(<LogLevelBadge level="DEBUG" />)
    const badge = container.querySelector('[data-slot="badge"]')
    expect(badge).toHaveStyle({ backgroundColor: '#58a6ff' })
  })

  it('applies correct background color for TRACE', () => {
    const { container } = render(<LogLevelBadge level="TRACE" />)
    const badge = container.querySelector('[data-slot="badge"]')
    expect(badge).toHaveStyle({ backgroundColor: '#bc8cff' })
  })

  it('applies custom className', () => {
    const { container } = render(<LogLevelBadge level="INFO" className="my-class" />)
    const badge = container.querySelector('[data-slot="badge"]')
    expect(badge).toHaveClass('my-class')
  })
})
