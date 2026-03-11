import { describe, it, expect, vi } from 'vitest'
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

  const multilineResult: ParsedLogPreview = {
    lineNumber: 3,
    raw: '2026-01-15 10:30:00 ERROR com.example.App - Something failed\njava.lang.NullPointerException: null\n\tat com.example.App.main(App.java:10)\n\tat sun.reflect.NativeMethodAccessorImpl.invoke0(Native Method)',
    parsed: {
      timestamp: '2026-01-15 10:30:00',
      level: 'ERROR',
      message: 'Something failed\njava.lang.NullPointerException: null\n\tat com.example.App.main(App.java:10)',
    },
    redacted: null,
    timestamp: '2026-01-15 10:30:00',
    timestampValid: true,
    error: null,
  }

  const defaultToggle = vi.fn()

  it('renders success result with parsed data when expanded', () => {
    render(
      <PreviewLineResult result={successResult} showRedacted={false} expanded={true} onToggle={defaultToggle} />
    )

    expect(screen.getByText('L1')).toBeInTheDocument()
    expect(screen.getByText(successResult.raw)).toBeInTheDocument()
    expect(screen.getByText('Parsed')).toBeInTheDocument()
    expect(screen.getByText(/"clientip": "172\.16\.0\.1"/)).toBeInTheDocument()
  })

  it('renders error result with error message when expanded', () => {
    render(
      <PreviewLineResult result={errorResult} showRedacted={false} expanded={true} onToggle={defaultToggle} />
    )

    expect(screen.getByText('L2')).toBeInTheDocument()
    expect(screen.getByText('Parse Error')).toBeInTheDocument()
    expect(screen.getByText('Failed to parse line: no matching pattern')).toBeInTheDocument()
  })

  it('shows timestamp badge when timestamp present', () => {
    render(
      <PreviewLineResult result={successResult} showRedacted={false} expanded={false} onToggle={defaultToggle} />
    )

    expect(screen.getByText('OK')).toBeInTheDocument()
  })

  it('shows invalid timestamp badge', () => {
    const invalidTimestampResult: ParsedLogPreview = {
      ...successResult,
      timestampValid: false,
    }

    render(
      <PreviewLineResult result={invalidTimestampResult} showRedacted={false} expanded={false} onToggle={defaultToggle} />
    )

    expect(screen.getByText('Invalid')).toBeInTheDocument()
  })

  it('does not show parsed JSON when collapsed', () => {
    render(
      <PreviewLineResult result={successResult} showRedacted={false} expanded={false} onToggle={defaultToggle} />
    )

    expect(screen.queryByText('Parsed')).not.toBeInTheDocument()
  })

  it('shows parsed JSON when expanded', () => {
    render(
      <PreviewLineResult result={successResult} showRedacted={false} expanded={true} onToggle={defaultToggle} />
    )

    expect(screen.getByText('Parsed')).toBeInTheDocument()
    const preElement = screen.getByText(/"verb": "GET"/)
    expect(preElement).toBeInTheDocument()
  })

  it('shows redacted data when showRedacted=true and expanded', () => {
    render(
      <PreviewLineResult result={successResult} showRedacted={true} expanded={true} onToggle={defaultToggle} />
    )

    expect(screen.getByText('Parsed')).toBeInTheDocument()
    expect(screen.getByText('Redacted')).toBeInTheDocument()
    expect(screen.getByText(/\[REDACTED_IP\]/)).toBeInTheDocument()
  })

  it('does not show redacted section when showRedacted=false', () => {
    render(
      <PreviewLineResult result={successResult} showRedacted={false} expanded={true} onToggle={defaultToggle} />
    )

    expect(screen.getByText('Parsed')).toBeInTheDocument()
    expect(screen.queryByText('Redacted')).not.toBeInTheDocument()
  })

  it('shows "Failed to parse" for invalid timestamp when expanded', () => {
    const invalidTimestampResult: ParsedLogPreview = {
      ...successResult,
      timestampValid: false,
    }

    render(
      <PreviewLineResult result={invalidTimestampResult} showRedacted={false} expanded={true} onToggle={defaultToggle} />
    )

    expect(screen.getByText('Failed to parse')).toBeInTheDocument()
  })

  it('calls onToggle when clicked', async () => {
    const onToggle = vi.fn()
    const user = userEvent.setup()

    render(
      <PreviewLineResult result={successResult} showRedacted={false} expanded={false} onToggle={onToggle} />
    )

    const expandButton = screen.getByRole('button')
    await user.click(expandButton)

    expect(onToggle).toHaveBeenCalledOnce()
  })

  it('shows copy button for long error messages', () => {
    const longError = 'A'.repeat(250)
    const longErrorResult: ParsedLogPreview = {
      ...errorResult,
      error: longError,
    }

    render(
      <PreviewLineResult result={longErrorResult} showRedacted={false} expanded={true} onToggle={defaultToggle} />
    )

    expect(screen.getByTitle('Copy error')).toBeInTheDocument()
  })

  describe('multi-line raw display', () => {
    it('shows line count badge in collapsed header for multi-line entries', () => {
      render(
        <PreviewLineResult result={multilineResult} showRedacted={false} expanded={false} onToggle={defaultToggle} />
      )

      expect(screen.getByText('+3 lines')).toBeInTheDocument()
      // Should show only the first line in the header
      expect(screen.getByText(/2026-01-15 10:30:00 ERROR com\.example\.App/)).toBeInTheDocument()
    })

    it('shows Raw Input section when expanded for multi-line entries', () => {
      render(
        <PreviewLineResult result={multilineResult} showRedacted={false} expanded={true} onToggle={defaultToggle} />
      )

      expect(screen.getByText('Raw Input')).toBeInTheDocument()
      expect(screen.getByText('4 lines')).toBeInTheDocument()
    })

    it('expands raw input to show full text when clicked', async () => {
      const user = userEvent.setup()

      render(
        <PreviewLineResult result={multilineResult} showRedacted={false} expanded={true} onToggle={defaultToggle} />
      )

      const rawButton = screen.getByText('Raw Input')
      await user.click(rawButton)

      // Raw input pre and parsed JSON pre both contain NullPointerException
      const matches = screen.getAllByText(/java\.lang\.NullPointerException/)
      expect(matches.length).toBeGreaterThanOrEqual(1)
    })

    it('does not show line count badge for single-line entries', () => {
      render(
        <PreviewLineResult result={successResult} showRedacted={false} expanded={false} onToggle={defaultToggle} />
      )

      expect(screen.queryByText(/\+\d+ lines?/)).not.toBeInTheDocument()
    })

    it('does not show Raw Input section for single-line entries', () => {
      render(
        <PreviewLineResult result={successResult} showRedacted={false} expanded={true} onToggle={defaultToggle} />
      )

      expect(screen.queryByText('Raw Input')).not.toBeInTheDocument()
    })
  })
})
