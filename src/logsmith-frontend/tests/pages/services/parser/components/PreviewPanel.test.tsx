import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { PreviewPanel } from '@/pages/services/parser/components/PreviewPanel'
import type { PreviewParserProfileResponse } from '@/types'

describe('PreviewPanel', () => {
  const defaultProps = {
    preview: null as PreviewParserProfileResponse | null,
    loading: false,
    error: null as string | null,
    hasRedaction: false,
  }

  it('shows loading spinner when loading=true', () => {
    render(<PreviewPanel {...defaultProps} loading={true} />)

    expect(screen.getByText('Running preview...')).toBeInTheDocument()
  })

  it('shows error message when error provided', () => {
    render(
      <PreviewPanel
        {...defaultProps}
        error="Failed to connect to parser service"
      />
    )

    expect(screen.getByText('Failed to connect to parser service')).toBeInTheDocument()
  })

  it('shows empty state when preview is null', () => {
    render(<PreviewPanel {...defaultProps} />)

    expect(
      screen.getByText('Paste sample logs and configure a parser to see preview results.')
    ).toBeInTheDocument()
  })

  it('renders results with success/failure counts', () => {
    const preview: PreviewParserProfileResponse = {
      results: [
        {
          lineNumber: 1,
          raw: '172.16.0.1 - - [15/Jan/2026:10:30:00 +0000] "GET /api/users HTTP/1.1" 200 1234',
          parsed: { clientip: '172.16.0.1', verb: 'GET', request: '/api/users' },
          redacted: null,
          timestamp: '15/Jan/2026:10:30:00 +0000',
          timestampValid: true,
          error: null,
        },
        {
          lineNumber: 2,
          raw: 'invalid log line',
          parsed: null,
          redacted: null,
          timestamp: null,
          timestampValid: false,
          error: 'Failed to parse line',
        },
        {
          lineNumber: 3,
          raw: '10.0.0.5 - admin [15/Jan/2026:10:31:00 +0000] "POST /api/login HTTP/1.1" 302 0',
          parsed: { clientip: '10.0.0.5', verb: 'POST', request: '/api/login' },
          redacted: null,
          timestamp: '15/Jan/2026:10:31:00 +0000',
          timestampValid: true,
          error: null,
        },
      ],
      errors: ['Failed to parse line'],
      successCount: 2,
      failureCount: 1,
    }

    render(<PreviewPanel {...defaultProps} preview={preview} />)

    // Success count
    expect(screen.getByText('2')).toBeInTheDocument()
    expect(screen.getByText('parsed')).toBeInTheDocument()

    // Failure count (singular "error" for count of 1)
    expect(screen.getByText('error')).toBeInTheDocument()
  })

  it('shows correct line count', () => {
    const preview: PreviewParserProfileResponse = {
      results: [
        {
          lineNumber: 1,
          raw: 'line 1',
          parsed: { message: 'line 1' },
          redacted: null,
          timestamp: null,
          timestampValid: false,
          error: null,
        },
        {
          lineNumber: 2,
          raw: 'line 2',
          parsed: { message: 'line 2' },
          redacted: null,
          timestamp: null,
          timestampValid: false,
          error: null,
        },
        {
          lineNumber: 3,
          raw: 'line 3',
          parsed: { message: 'line 3' },
          redacted: null,
          timestamp: null,
          timestampValid: false,
          error: null,
        },
      ],
      errors: [],
      successCount: 3,
      failureCount: 0,
    }

    render(<PreviewPanel {...defaultProps} preview={preview} />)

    expect(screen.getByText('3 lines')).toBeInTheDocument()
  })

  it('shows singular "line" for single result', () => {
    const preview: PreviewParserProfileResponse = {
      results: [
        {
          lineNumber: 1,
          raw: 'single line',
          parsed: { message: 'single line' },
          redacted: null,
          timestamp: null,
          timestampValid: false,
          error: null,
        },
      ],
      errors: [],
      successCount: 1,
      failureCount: 0,
    }

    render(<PreviewPanel {...defaultProps} preview={preview} />)

    expect(screen.getByText('1 line')).toBeInTheDocument()
  })

  it('does not show failure section when failureCount is 0', () => {
    const preview: PreviewParserProfileResponse = {
      results: [
        {
          lineNumber: 1,
          raw: 'good line',
          parsed: { message: 'good line' },
          redacted: null,
          timestamp: null,
          timestampValid: false,
          error: null,
        },
      ],
      errors: [],
      successCount: 1,
      failureCount: 0,
    }

    render(<PreviewPanel {...defaultProps} preview={preview} />)

    expect(screen.queryByText('error')).not.toBeInTheDocument()
    expect(screen.queryByText('errors')).not.toBeInTheDocument()
  })
})
