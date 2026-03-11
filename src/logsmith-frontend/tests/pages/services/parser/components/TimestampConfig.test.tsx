import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { TimestampConfig } from '@/pages/services/parser/components/TimestampConfig'

describe('TimestampConfig', () => {
  const defaultProps = {
    timestampField: '',
    timestampFormat: '',
    timestampSource: 'INGEST_TIME' as const,
    onFieldChange: vi.fn(),
    onFormatChange: vi.fn(),
    onSourceChange: vi.fn(),
    availableFields: [] as string[],
  }

  it('renders INGEST_TIME mode by default', () => {
    render(<TimestampConfig {...defaultProps} />)

    expect(screen.getByText(/Logs will be timestamped/)).toBeInTheDocument()
    expect(screen.queryByText('Timestamp Field')).not.toBeInTheDocument()
  })

  it('shows field controls in FIELD mode', () => {
    render(
      <TimestampConfig
        {...defaultProps}
        timestampSource="FIELD"
      />
    )

    expect(screen.getByText('Timestamp Field')).toBeInTheDocument()
    expect(screen.getByText('Timestamp Format')).toBeInTheDocument()
  })

  it('shows field dropdown when availableFields provided in FIELD mode', () => {
    render(
      <TimestampConfig
        {...defaultProps}
        timestampSource="FIELD"
        availableFields={['timestamp', 'date', '@timestamp']}
      />
    )

    const triggers = screen.getAllByRole('combobox')
    expect(triggers.length).toBeGreaterThanOrEqual(2)
  })

  it('shows text input when no available fields in FIELD mode', () => {
    render(<TimestampConfig {...defaultProps} timestampSource="FIELD" availableFields={[]} />)

    const input = screen.getByPlaceholderText('e.g., timestamp, @timestamp')
    expect(input).toBeInTheDocument()
  })

  it('calls onFieldChange when text input changes', async () => {
    const onFieldChange = vi.fn()
    const user = userEvent.setup()

    render(
      <TimestampConfig
        {...defaultProps}
        timestampSource="FIELD"
        onFieldChange={onFieldChange}
        availableFields={[]}
      />
    )

    const input = screen.getByPlaceholderText('e.g., timestamp, @timestamp')
    await user.type(input, 'timestamp')

    expect(onFieldChange).toHaveBeenCalled()
  })

  it('shows format dropdown with common formats in FIELD mode', async () => {
    const user = userEvent.setup()

    render(<TimestampConfig {...defaultProps} timestampSource="FIELD" />)

    const formatTrigger = screen.getAllByRole('combobox')[0]
    await user.click(formatTrigger)

    expect(screen.getByText('ISO 8601 (auto)')).toBeInTheDocument()
    expect(screen.getByText('dd/MMM/yyyy:HH:mm:ss Z (Apache)')).toBeInTheDocument()
    expect(screen.getByText('MMM dd HH:mm:ss (Syslog)')).toBeInTheDocument()
    expect(screen.getByText('Unix Epoch (seconds)')).toBeInTheDocument()
    expect(screen.getByText('Unix Epoch (milliseconds)')).toBeInTheDocument()
    expect(screen.getByText('Custom...')).toBeInTheDocument()
    expect(screen.getAllByText('None').length).toBeGreaterThanOrEqual(1)
  })

  it('selecting "Custom..." shows the custom input', async () => {
    const onFormatChange = vi.fn()
    const user = userEvent.setup()

    render(
      <TimestampConfig
        {...defaultProps}
        timestampSource="FIELD"
        onFormatChange={onFormatChange}
      />
    )

    const formatTrigger = screen.getAllByRole('combobox')[0]
    await user.click(formatTrigger)
    await user.click(screen.getByText('Custom...'))

    const customInput = screen.getByPlaceholderText('Custom format pattern')
    expect(customInput).toBeInTheDocument()

    // Restores saved custom format (empty initially)
    expect(onFormatChange).toHaveBeenCalledWith('')
  })

  it('selecting a known format hides custom input', async () => {
    const onFormatChange = vi.fn()
    const user = userEvent.setup()

    render(
      <TimestampConfig
        {...defaultProps}
        timestampSource="FIELD"
        timestampFormat="some-custom-format"
        onFormatChange={onFormatChange}
      />
    )

    expect(screen.getByPlaceholderText('Custom format pattern')).toBeInTheDocument()

    const formatTrigger = screen.getAllByRole('combobox')[0]
    await user.click(formatTrigger)
    await user.click(screen.getByText('ISO 8601 (auto)'))

    expect(screen.queryByPlaceholderText('Custom format pattern')).not.toBeInTheDocument()
    expect(onFormatChange).toHaveBeenCalledWith('ISO8601')
  })

  it('selecting "None" clears format', async () => {
    const onFormatChange = vi.fn()
    const user = userEvent.setup()

    render(
      <TimestampConfig
        {...defaultProps}
        timestampSource="FIELD"
        timestampFormat="ISO8601"
        onFormatChange={onFormatChange}
      />
    )

    const formatTrigger = screen.getAllByRole('combobox')[0]
    await user.click(formatTrigger)
    await user.click(screen.getByText('None'))

    expect(onFormatChange).toHaveBeenCalledWith('')
  })

  it('calls onSourceChange when toggling source', async () => {
    const onSourceChange = vi.fn()
    const user = userEvent.setup()

    render(
      <TimestampConfig
        {...defaultProps}
        onSourceChange={onSourceChange}
      />
    )

    await user.click(screen.getByText('Extract from log field'))
    expect(onSourceChange).toHaveBeenCalledWith('FIELD')
  })
})
