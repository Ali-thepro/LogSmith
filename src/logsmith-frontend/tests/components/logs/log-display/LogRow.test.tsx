import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import { LogRow } from '@/components/logs/log-display/LogRow'
import type { LogEntry } from '@/types'

const mockEntry: LogEntry = {
  id: 'doc-1',
  timestamp: '2026-04-04T14:32:01.234Z',
  level: 'ERROR',
  message: 'Connection refused to database',
  raw: 'raw log line',
  fields: {},
}

describe('LogRow', () => {
  const defaultProps = {
    entry: mockEntry,
    isExpanded: false,
    onToggleExpand: vi.fn(),
    wrapLines: false,
    displayMs: false,
    style: {},
  }

  it('renders the log level badge', () => {
    render(<LogRow {...defaultProps} />)
    expect(screen.getByText('ERROR')).toBeInTheDocument()
  })

  it('renders the message text', () => {
    render(<LogRow {...defaultProps} />)
    expect(screen.getByText('Connection refused to database')).toBeInTheDocument()
  })

  it('renders timestamp without ms by default', () => {
    render(<LogRow {...defaultProps} />)
    // The timestamp should show HH:mm:ss (local time)
    const timestampEl = screen.getByText(/\d{2}:\d{2}:\d{2}$/)
    expect(timestampEl).toBeInTheDocument()
  })

  it('renders timestamp with ms when displayMs is true', () => {
    render(<LogRow {...defaultProps} displayMs={true} />)
    const timestampEl = screen.getByText(/\d{2}:\d{2}:\d{2}\.\d{3}/)
    expect(timestampEl).toBeInTheDocument()
  })

  it('calls onToggleExpand when clicked', () => {
    const onToggle = vi.fn()
    render(<LogRow {...defaultProps} onToggleExpand={onToggle} />)
    fireEvent.click(screen.getByText('Connection refused to database'))
    expect(onToggle).toHaveBeenCalledWith('doc-1')
  })

  it('shows dash for null timestamp', () => {
    const entry = { ...mockEntry, timestamp: null }
    render(<LogRow {...defaultProps} entry={entry} />)
    expect(screen.getByText('\u2014')).toBeInTheDocument()
  })

  it('falls back to raw when message is null', () => {
    const entry = { ...mockEntry, message: null }
    render(<LogRow {...defaultProps} entry={entry} />)
    expect(screen.getByText('raw log line')).toBeInTheDocument()
  })

  it('applies truncate class when wrapLines is false', () => {
    const { container } = render(<LogRow {...defaultProps} wrapLines={false} />)
    const messageEl = container.querySelector('.truncate')
    expect(messageEl).toBeInTheDocument()
  })

  it('applies whitespace-pre-wrap when wrapLines is true', () => {
    const { container } = render(<LogRow {...defaultProps} wrapLines={true} />)
    const messageEl = container.querySelector('.whitespace-pre-wrap')
    expect(messageEl).toBeInTheDocument()
  })
})
