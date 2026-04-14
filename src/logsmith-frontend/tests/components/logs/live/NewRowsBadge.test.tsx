import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { NewRowsBadge } from '@/components/logs/live/NewRowsBadge'

describe('NewRowsBadge', () => {
  it('does not render when not frozen', () => {
    const { container } = render(
      <NewRowsBadge pendingCount={5} frozen={false} onClick={() => {}} />,
    )
    expect(container.firstChild).toBeNull()
  })

  it('does not render when pendingCount is 0', () => {
    const { container } = render(
      <NewRowsBadge pendingCount={0} frozen={true} onClick={() => {}} />,
    )
    expect(container.firstChild).toBeNull()
  })

  it('renders count and calls onClick', async () => {
    const onClick = vi.fn()
    render(<NewRowsBadge pendingCount={7} frozen={true} onClick={onClick} />)
    const btn = screen.getByRole('button', { name: /7 new/ })
    await userEvent.click(btn)
    expect(onClick).toHaveBeenCalledTimes(1)
  })

  it('renders with pendingCount=1', () => {
    render(<NewRowsBadge pendingCount={1} frozen={true} onClick={() => {}} />)
    expect(screen.getByRole('button', { name: /1 new/ })).toBeInTheDocument()
  })
})
