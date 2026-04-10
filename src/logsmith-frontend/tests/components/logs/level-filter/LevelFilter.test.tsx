import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import { LevelFilter } from '@/components/logs/level-filter/LevelFilter'

const mockLevels = {
  ERROR: 150,
  WARN: 320,
  INFO: 8400,
  DEBUG: 42,
  TRACE: 5,
}

describe('LevelFilter', () => {
  it('renders all levels with counts', () => {
    render(
      <LevelFilter levels={mockLevels} activeLevels={[]} onToggleLevel={vi.fn()} loading={false} />
    )
    expect(screen.getByText(/ERROR/)).toBeInTheDocument()
    expect(screen.getByText(/WARN/)).toBeInTheDocument()
    expect(screen.getByText(/INFO/)).toBeInTheDocument()
    expect(screen.getByText(/DEBUG/)).toBeInTheDocument()
    expect(screen.getByText(/TRACE/)).toBeInTheDocument()
  })

  it('formats counts with K suffix', () => {
    render(
      <LevelFilter levels={mockLevels} activeLevels={[]} onToggleLevel={vi.fn()} loading={false} />
    )
    expect(screen.getByText(/8.4K/)).toBeInTheDocument()
  })

  it('calls onToggleLevel when a level is clicked', () => {
    const onToggle = vi.fn()
    render(
      <LevelFilter levels={mockLevels} activeLevels={[]} onToggleLevel={onToggle} loading={false} />
    )
    fireEvent.click(screen.getByText(/ERROR/))
    expect(onToggle).toHaveBeenCalledWith('ERROR')
  })

  it('applies reduced opacity to inactive levels', () => {
    render(
      <LevelFilter levels={mockLevels} activeLevels={['ERROR']} onToggleLevel={vi.fn()} loading={false} />
    )
    const warnButton = screen.getByText(/WARN/).closest('button')
    expect(warnButton).toHaveClass('opacity-40')
    const errorButton = screen.getByText(/ERROR/).closest('button')
    expect(errorButton).not.toHaveClass('opacity-40')
  })

  it('shows skeletons when loading with no data', () => {
    const { container } = render(
      <LevelFilter levels={{}} activeLevels={[]} onToggleLevel={vi.fn()} loading={true} />
    )
    const skeletons = container.querySelectorAll('.animate-pulse')
    expect(skeletons.length).toBe(5)
  })

  it('does not render levels not present in data', () => {
    render(
      <LevelFilter levels={{ ERROR: 10, INFO: 20 }} activeLevels={[]} onToggleLevel={vi.fn()} loading={false} />
    )
    expect(screen.getByText(/ERROR/)).toBeInTheDocument()
    expect(screen.getByText(/INFO/)).toBeInTheDocument()
    expect(screen.queryByText(/WARN/)).not.toBeInTheDocument()
  })
})
