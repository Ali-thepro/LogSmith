import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { DurationPicker } from '@/pages/alerts/components/DurationPicker'

describe('DurationPicker', () => {
  it('renders "Currently" text for known presets and calls onChange when preset clicked', async () => {
    const onChange = vi.fn()
    const user = userEvent.setup()

    render(
      <DurationPicker
        value={60}
        onChange={onChange}
        label="Test duration"
      />
    )

    expect(screen.getByText('Test duration')).toBeInTheDocument()
    expect(screen.getByText('Currently: 1 minute')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: '5m' }))
    expect(onChange).toHaveBeenCalledWith(300)
  })

  it('calls onChange when custom value is changed', async () => {
    const onChange = vi.fn()
    const user = userEvent.setup()

    render(
      <DurationPicker
        value={120}
        onChange={onChange}
        label="Test duration"
      />
    )

    const input = screen.getByRole('spinbutton')
    await user.clear(input)
    await user.type(input, '180')

    expect(onChange).toHaveBeenCalled()
  })
})

