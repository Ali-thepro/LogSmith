import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import { FilterPill } from '@/components/logs/filters/FilterPill'
import type { FieldFilter } from '@/types'

const baseFilter: FieldFilter = {
  id: 'host:server-1',
  field: 'host',
  value: 'server-1',
  enabled: true,
  negated: false,
}

describe('FilterPill', () => {
  it('renders field and value', () => {
    render(
      <FilterPill filter={baseFilter} onToggle={vi.fn()} onNegate={vi.fn()} onRemove={vi.fn()} />
    )
    expect(screen.getByText('host')).toBeInTheDocument()
    expect(screen.getByText('server-1')).toBeInTheDocument()
  })

  it('shows NOT when negated', () => {
    const negated = { ...baseFilter, negated: true }
    render(
      <FilterPill filter={negated} onToggle={vi.fn()} onNegate={vi.fn()} onRemove={vi.fn()} />
    )
    expect(screen.getByText('NOT')).toBeInTheDocument()
  })

  it('has reduced opacity when disabled', () => {
    const disabled = { ...baseFilter, enabled: false }
    const { container } = render(
      <FilterPill filter={disabled} onToggle={vi.fn()} onNegate={vi.fn()} onRemove={vi.fn()} />
    )
    const badge = container.querySelector('[data-slot="badge"]')
    expect(badge).toHaveClass('opacity-40')
  })

  it('calls onToggle when pill body is clicked', () => {
    const onToggle = vi.fn()
    const { container } = render(
      <FilterPill filter={baseFilter} onToggle={onToggle} onNegate={vi.fn()} onRemove={vi.fn()} />
    )
    const badge = container.querySelector('[data-slot="badge"]')!
    fireEvent.click(badge)
    expect(onToggle).toHaveBeenCalledWith('host:server-1')
  })

  it('calls onRemove when X button is clicked', () => {
    const onRemove = vi.fn()
    render(
      <FilterPill filter={baseFilter} onToggle={vi.fn()} onNegate={vi.fn()} onRemove={onRemove} />
    )
    const removeBtn = screen.getByTitle('Remove filter')
    fireEvent.click(removeBtn)
    expect(onRemove).toHaveBeenCalledWith('host:server-1')
  })

  it('calls onNegate when negate button is clicked', () => {
    const onNegate = vi.fn()
    render(
      <FilterPill filter={baseFilter} onToggle={vi.fn()} onNegate={onNegate} onRemove={vi.fn()} />
    )
    const negateBtn = screen.getByTitle('Toggle NOT')
    fireEvent.click(negateBtn)
    expect(onNegate).toHaveBeenCalledWith('host:server-1')
  })
})
