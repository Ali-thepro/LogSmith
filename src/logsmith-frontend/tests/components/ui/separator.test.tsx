import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { createRef } from 'react'
import { Separator } from '@/components/ui/separator'

describe('Separator', () => {
  it('renders a separator element', () => {
    render(<Separator data-testid="separator" />)

    const separator = screen.getByTestId('separator')
    expect(separator).toBeInTheDocument()
  })

  it('has correct role attribute', () => {
    render(<Separator data-testid="separator" />)

    const separator = screen.getByTestId('separator')
    expect(separator).toHaveAttribute('role', 'none')
  })

  it('applies default styling for horizontal orientation', () => {
    render(<Separator data-testid="separator" />)

    const separator = screen.getByTestId('separator')
    expect(separator).toHaveClass('shrink-0', 'bg-border')
    expect(separator.className).toContain('data-[orientation=horizontal]:h-px')
    expect(separator.className).toContain('data-[orientation=horizontal]:w-full')
  })

  it('applies vertical styling when orientation is vertical', () => {
    render(<Separator orientation="vertical" data-testid="separator" />)

    const separator = screen.getByTestId('separator')
    expect(separator).toHaveClass('shrink-0', 'bg-border')
    expect(separator.className).toContain('data-[orientation=vertical]:h-full')
    expect(separator.className).toContain('data-[orientation=vertical]:w-px')
  })

  it('accepts and applies custom className', () => {
    render(<Separator className="custom-separator" data-testid="separator" />)

    const separator = screen.getByTestId('separator')
    expect(separator).toHaveClass('custom-separator')
  })

  it('forwards ref to the separator element', () => {
    const ref = createRef<HTMLDivElement>()
    render(<Separator ref={ref} />)

    expect(ref.current).toBeDefined()
  })

  it('is decorative by default', () => {
    render(<Separator data-testid="separator" />)

    const separator = screen.getByTestId('separator')
    // When decorative, role should be "none"
    expect(separator).toHaveAttribute('role', 'none')
  })

  it('has separator role when not decorative', () => {
    render(<Separator decorative={false} data-testid="separator" />)

    const separator = screen.getByTestId('separator')
    expect(separator).toHaveAttribute('role', 'separator')
  })

  it('does not set aria-orientation for horizontal (default)', () => {
    // According to ARIA spec, horizontal is the default and doesn't need to be set explicitly
    render(<Separator decorative={false} orientation="horizontal" data-testid="separator" />)

    const separator = screen.getByTestId('separator')
    // Radix doesn't set aria-orientation for horizontal as it's the default
    expect(separator).not.toHaveAttribute('aria-orientation')
  })

  it('sets correct aria-orientation for vertical', () => {
    render(<Separator decorative={false} orientation="vertical" data-testid="separator" />)

    const separator = screen.getByTestId('separator')
    expect(separator).toHaveAttribute('aria-orientation', 'vertical')
  })

  it('accepts additional HTML attributes', () => {
    render(
      <Separator
        data-testid="separator"
        id="my-separator"
        aria-label="content divider"
      />
    )

    const separator = screen.getByTestId('separator')
    expect(separator).toHaveAttribute('id', 'my-separator')
    expect(separator).toHaveAttribute('aria-label', 'content divider')
  })

  it('can be used in horizontal layout', () => {
    render(
      <div className="flex flex-col">
        <div>Content above</div>
        <Separator data-testid="separator" />
        <div>Content below</div>
      </div>
    )

    const separator = screen.getByTestId('separator')
    expect(separator).toBeInTheDocument()
    expect(separator.className).toContain('data-[orientation=horizontal]:w-full')
    expect(separator.className).toContain('data-[orientation=horizontal]:h-px')
  })

  it('can be used in vertical layout', () => {
    render(
      <div className="flex flex-row h-20">
        <div>Content left</div>
        <Separator orientation="vertical" data-testid="separator" />
        <div>Content right</div>
      </div>
    )

    const separator = screen.getByTestId('separator')
    expect(separator).toBeInTheDocument()
    expect(separator.className).toContain('data-[orientation=vertical]:h-full')
    expect(separator.className).toContain('data-[orientation=vertical]:w-px')
  })
})
