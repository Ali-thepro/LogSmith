import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { LiveToggle } from '@/components/logs/live/LiveToggle'

describe('LiveToggle', () => {
  it('renders the LIVE label and is unpressed by default', () => {
    render(<LiveToggle enabled={false} onToggle={() => {}} />)
    const btn = screen.getByRole('button', { name: /enable live tail/i })
    expect(btn).toHaveAttribute('aria-pressed', 'false')
  })

  it('reflects enabled state via aria-pressed', () => {
    render(<LiveToggle enabled onToggle={() => {}} />)
    expect(
      screen.getByRole('button', { name: /disable live tail/i }),
    ).toHaveAttribute('aria-pressed', 'true')
  })

  it('calls onToggle when clicked', async () => {
    const onToggle = vi.fn()
    render(<LiveToggle enabled={false} onToggle={onToggle} />)
    await userEvent.click(screen.getByRole('button'))
    expect(onToggle).toHaveBeenCalledTimes(1)
  })

  it('is disabled when disabled=true', () => {
    render(
      <LiveToggle
        enabled={false}
        disabled
        disabledReason="Archives are static"
        onToggle={() => {}}
      />,
    )
    expect(screen.getByRole('button')).toBeDisabled()
  })
})
