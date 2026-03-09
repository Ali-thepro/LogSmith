import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { PreviewLineResult } from '@/pages/services/parser/components/PreviewLineResult'
import type { ParsedLogPreview } from '@/types'

describe('PreviewLineResult', () => {
  const successResult: ParsedLogPreview = {
    lineNumber: 1,
    raw: '172.16.0.1 - - [15/Jan/2026:10:30:00 +0000] "GET /api/users HTTP/1.1" 200 1234',
    parsed: {
      clientip: '172.16.0.1',
      verb: 'GET',
      request: '/api/users',
      response: '200',
      bytes: '1234',
    },
    redacted: {
      clientip: '[REDACTED_IP]',
      verb: 'GET',
      request: '/api/users',
      response: '200',
      bytes: '1234',
    },
    timestamp: '15/Jan/2026:10:30:00 +0000',
    timestampValid: true,
    error: null,
  }

  const errorResult: ParsedLogPreview = {
    lineNumber: 2,
    raw: 'invalid log line that cannot be parsed',
    parsed: null,
    redacted: null,
    timestamp: null,
    timestampValid: false,
    error: 'Failed to parse line: no matching pattern',
  }

  it('renders success result with parsed data', async () => {
    const user = userEvent.setup()

    render(<PreviewLineResult result={successResult} showRedacted={false} />)

    // Line number and raw text should be visible
    expect(screen.getByText('L1')).toBeInTheDocument()
    expect(screen.getByText(successResult.raw)).toBeInTheDocument()

    // Expand to see parsed JSON
    const expandButton = screen.getByRole('button')
    await user.click(expandButton)

    expect(screen.getByText('Parsed')).toBeInTheDocument()
    // The parsed JSON is rendered in a <pre> tag
    expect(screen.getByText(/"clientip": "172\.16\.0\.1"/)).toBeInTheDocument()
  })

  it('renders error result with error message', () => {
    render(<PreviewLineResult result={errorResult} showRedacted={false} />)

    // Error results auto-expand (expanded defaults to true when error !== null)
    expect(screen.getByText('L2')).toBeInTheDocument()
    expect(screen.getByText('Failed to parse line: no matching pattern')).toBeInTheDocument()
  })

  it('shows timestamp badge when timestamp present', () => {
    render(<PreviewLineResult result={successResult} showRedacted={false} />)

    // Valid timestamp shows "OK" badge
    expect(screen.getByText('OK')).toBeInTheDocument()
  })

  it('shows invalid timestamp badge', () => {
    const invalidTimestampResult: ParsedLogPreview = {
      ...successResult,
      timestampValid: false,
    }

    render(<PreviewLineResult result={invalidTimestampResult} showRedacted={false} />)

    expect(screen.getByText('Invalid')).toBeInTheDocument()
  })

  it('expands to show parsed JSON', async () => {
    const user = userEvent.setup()

    render(<PreviewLineResult result={successResult} showRedacted={false} />)

    // Initially collapsed for success results
    expect(screen.queryByText('Parsed')).not.toBeInTheDocument()

    // Click to expand
    const expandButton = screen.getByRole('button')
    await user.click(expandButton)

    // Now parsed section should be visible
    expect(screen.getByText('Parsed')).toBeInTheDocument()

    // Verify parsed JSON content is displayed
    const preElement = screen.getByText(/"verb": "GET"/)
    expect(preElement).toBeInTheDocument()
  })

  it('shows redacted data when showRedacted=true', async () => {
    const user = userEvent.setup()

    render(<PreviewLineResult result={successResult} showRedacted={true} />)

    // Expand the result
    const expandButton = screen.getByRole('button')
    await user.click(expandButton)

    // Both Parsed and Redacted sections should be visible
    expect(screen.getByText('Parsed')).toBeInTheDocument()
    expect(screen.getByText('Redacted')).toBeInTheDocument()

    // Redacted IP should be shown
    expect(screen.getByText(/\[REDACTED_IP\]/)).toBeInTheDocument()
  })

  it('does not show redacted section when showRedacted=false', async () => {
    const user = userEvent.setup()

    render(<PreviewLineResult result={successResult} showRedacted={false} />)

    // Expand the result
    const expandButton = screen.getByRole('button')
    await user.click(expandButton)

    expect(screen.getByText('Parsed')).toBeInTheDocument()
    expect(screen.queryByText('Redacted')).not.toBeInTheDocument()
  })

  it('shows "Failed to parse" for invalid timestamp when expanded', async () => {
    const user = userEvent.setup()
    const invalidTimestampResult: ParsedLogPreview = {
      ...successResult,
      timestampValid: false,
    }

    render(<PreviewLineResult result={invalidTimestampResult} showRedacted={false} />)

    // Expand the result
    const expandButton = screen.getByRole('button')
    await user.click(expandButton)

    expect(screen.getByText('Failed to parse')).toBeInTheDocument()
  })

  it('collapses when clicked again', async () => {
    const user = userEvent.setup()

    render(<PreviewLineResult result={successResult} showRedacted={false} />)

    const expandButton = screen.getByRole('button')

    // Expand
    await user.click(expandButton)
    expect(screen.getByText('Parsed')).toBeInTheDocument()

    // Collapse
    await user.click(expandButton)
    expect(screen.queryByText('Parsed')).not.toBeInTheDocument()
  })
})
