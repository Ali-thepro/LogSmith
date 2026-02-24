import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { createRef } from 'react'
import { Label } from '@/components/ui/label'

describe('Label', () => {
  it('renders a label element', () => {
    render(<Label>Test Label</Label>)

    const label = screen.getByText('Test Label')
    expect(label).toBeInTheDocument()
    expect(label.tagName).toBe('LABEL')
  })

  it('renders children correctly', () => {
    render(
      <Label>
        <span>Child element</span>
      </Label>
    )

    expect(screen.getByText('Child element')).toBeInTheDocument()
  })

  it('applies default styling', () => {
    render(<Label>Test Label</Label>)

    const label = screen.getByText('Test Label')
    expect(label).toHaveClass('text-sm', 'font-medium', 'leading-none')
  })

  it('accepts and applies custom className', () => {
    render(<Label className="custom-class">Test Label</Label>)

    const label = screen.getByText('Test Label')
    expect(label).toHaveClass('custom-class')
  })

  it('accepts htmlFor prop', () => {
    render(<Label htmlFor="email-input">Email</Label>)

    const label = screen.getByText('Email')
    expect(label).toHaveAttribute('for', 'email-input')
  })

  it('forwards ref to the label element', () => {
    const ref = createRef<HTMLLabelElement>()
    render(<Label ref={ref}>Test Label</Label>)

    expect(ref.current).toBeInstanceOf(HTMLLabelElement)
    expect(ref.current?.tagName).toBe('LABEL')
  })

  it('associates label with input via htmlFor', () => {
    render(
      <>
        <Label htmlFor="test-input">Test Label</Label>
        <input id="test-input" type="text" />
      </>
    )

    const label = screen.getByText('Test Label')
    const input = screen.getByRole('textbox')

    expect(label).toHaveAttribute('for', 'test-input')
    expect(input).toHaveAttribute('id', 'test-input')
  })

  it('applies peer-disabled styles when associated input is disabled', () => {
    render(<Label>Test Label</Label>)

    const label = screen.getByText('Test Label')
    expect(label).toHaveClass('peer-disabled:cursor-not-allowed', 'peer-disabled:opacity-50')
  })

  it('accepts additional props', () => {
    render(<Label data-testid="test-label">Test Label</Label>)

    const label = screen.getByTestId('test-label')
    expect(label).toBeInTheDocument()
  })

  it('renders with empty children', () => {
    render(<Label data-testid="empty-label" />)

    const label = screen.getByTestId('empty-label')
    expect(label).toBeInTheDocument()
  })
})
