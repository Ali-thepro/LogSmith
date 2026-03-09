import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { TimestampConfig } from '@/pages/services/parser/components/TimestampConfig'

describe('TimestampConfig', () => {
  const defaultProps = {
    timestampField: '',
    timestampFormat: '',
    onFieldChange: vi.fn(),
    onFormatChange: vi.fn(),
    availableFields: [] as string[],
  }

  it('renders with empty fields', () => {
    render(<TimestampConfig {...defaultProps} />)

    expect(screen.getByText('Timestamp Field')).toBeInTheDocument()
    expect(screen.getByText('Timestamp Format')).toBeInTheDocument()
  })

  it('shows field dropdown when availableFields provided', () => {
    render(
      <TimestampConfig
        {...defaultProps}
        availableFields={['timestamp', 'date', '@timestamp']}
      />
    )

    // When fields are provided, a Select trigger is rendered instead of a text input
    const triggers = screen.getAllByRole('combobox')
    // First combobox is the field dropdown, second is the format dropdown
    expect(triggers.length).toBeGreaterThanOrEqual(2)
  })

  it('shows text input when no available fields', () => {
    render(<TimestampConfig {...defaultProps} availableFields={[]} />)

    const input = screen.getByPlaceholderText('e.g., timestamp, @timestamp')
    expect(input).toBeInTheDocument()
  })

  it('calls onFieldChange when text input changes', async () => {
    const onFieldChange = vi.fn()
    const user = userEvent.setup()

    render(
      <TimestampConfig
        {...defaultProps}
        onFieldChange={onFieldChange}
        availableFields={[]}
      />
    )

    const input = screen.getByPlaceholderText('e.g., timestamp, @timestamp')
    await user.type(input, 'timestamp')

    expect(onFieldChange).toHaveBeenCalled()
  })

  it('shows format dropdown with common formats', async () => {
    const user = userEvent.setup()

    render(<TimestampConfig {...defaultProps} />)

    // Click the format Select trigger (second combobox)
    const formatTrigger = screen.getAllByRole('combobox')[0]
    await user.click(formatTrigger)

    // Common formats should be visible in the dropdown
    expect(screen.getByText('ISO 8601 (auto)')).toBeInTheDocument()
    expect(screen.getByText('dd/MMM/yyyy:HH:mm:ss Z (Apache)')).toBeInTheDocument()
    expect(screen.getByText('MMM dd HH:mm:ss (Syslog)')).toBeInTheDocument()
    expect(screen.getByText('Unix Epoch (seconds)')).toBeInTheDocument()
    expect(screen.getByText('Unix Epoch (milliseconds)')).toBeInTheDocument()
    expect(screen.getByText('Custom...')).toBeInTheDocument()
    // "None" may appear in both the trigger (selected) and dropdown content
    expect(screen.getAllByText('None').length).toBeGreaterThanOrEqual(1)
  })

  it('selecting "Custom..." shows the custom input and keeps it visible', async () => {
    const onFormatChange = vi.fn()
    const user = userEvent.setup()

    render(
      <TimestampConfig
        {...defaultProps}
        onFormatChange={onFormatChange}
      />
    )

    // Open format dropdown and select Custom
    const formatTrigger = screen.getAllByRole('combobox')[0]
    await user.click(formatTrigger)
    await user.click(screen.getByText('Custom...'))

    // Custom input should appear
    const customInput = screen.getByPlaceholderText('Custom format pattern')
    expect(customInput).toBeInTheDocument()

    // onFormatChange called with '' when switching to custom mode
    expect(onFormatChange).toHaveBeenCalledWith('')
  })

  it('selecting a known format hides custom input', async () => {
    const onFormatChange = vi.fn()
    const user = userEvent.setup()

    // Start in custom mode (non-known, non-empty format)
    render(
      <TimestampConfig
        {...defaultProps}
        timestampFormat="some-custom-format"
        onFormatChange={onFormatChange}
      />
    )

    // Custom input should be visible initially because format is not a known format
    expect(screen.getByPlaceholderText('Custom format pattern')).toBeInTheDocument()

    // Open the format dropdown and select a known format
    const formatTrigger = screen.getAllByRole('combobox')[0]
    await user.click(formatTrigger)
    await user.click(screen.getByText('ISO 8601 (auto)'))

    // Custom input should be gone now
    expect(screen.queryByPlaceholderText('Custom format pattern')).not.toBeInTheDocument()
    expect(onFormatChange).toHaveBeenCalledWith('ISO8601')
  })

  it('selecting "None" clears format', async () => {
    const onFormatChange = vi.fn()
    const user = userEvent.setup()

    render(
      <TimestampConfig
        {...defaultProps}
        timestampFormat="ISO8601"
        onFormatChange={onFormatChange}
      />
    )

    // Open the format dropdown and select None
    const formatTrigger = screen.getAllByRole('combobox')[0]
    await user.click(formatTrigger)
    await user.click(screen.getByText('None'))

    expect(onFormatChange).toHaveBeenCalledWith('')
  })
})
