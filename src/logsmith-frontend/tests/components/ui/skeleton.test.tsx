import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { Skeleton } from '@/components/ui/skeleton'

describe('Skeleton', () => {
  it('renders a skeleton element', () => {
    render(<Skeleton data-testid="skeleton" />)

    const skeleton = screen.getByTestId('skeleton')
    expect(skeleton).toBeInTheDocument()
  })

  it('renders as a div element', () => {
    render(<Skeleton data-testid="skeleton" />)

    const skeleton = screen.getByTestId('skeleton')
    expect(skeleton.tagName).toBe('DIV')
  })

  it('applies default styling', () => {
    render(<Skeleton data-testid="skeleton" />)

    const skeleton = screen.getByTestId('skeleton')
    expect(skeleton).toHaveClass('animate-pulse', 'rounded-md', 'bg-muted')
  })

  it('accepts and applies custom className', () => {
    render(<Skeleton className="custom-class" data-testid="skeleton" />)

    const skeleton = screen.getByTestId('skeleton')
    expect(skeleton).toHaveClass('custom-class')
  })

  it('accepts width and height via className', () => {
    render(<Skeleton className="h-4 w-[250px]" data-testid="skeleton" />)

    const skeleton = screen.getByTestId('skeleton')
    expect(skeleton).toHaveClass('h-4', 'w-[250px]')
  })

  it('accepts additional HTML attributes', () => {
    render(
      <Skeleton
        data-testid="skeleton"
        aria-label="Loading content"
        role="progressbar"
      />
    )

    const skeleton = screen.getByTestId('skeleton')
    expect(skeleton).toHaveAttribute('aria-label', 'Loading content')
    expect(skeleton).toHaveAttribute('role', 'progressbar')
  })

  it('can be used as a text placeholder', () => {
    render(<Skeleton className="h-4 w-3/4" data-testid="text-skeleton" />)

    const skeleton = screen.getByTestId('text-skeleton')
    expect(skeleton).toHaveClass('h-4', 'w-3/4')
  })

  it('can be used as a circle (avatar placeholder)', () => {
    render(<Skeleton className="h-12 w-12 rounded-full" data-testid="avatar-skeleton" />)

    const skeleton = screen.getByTestId('avatar-skeleton')
    expect(skeleton).toHaveClass('h-12', 'w-12', 'rounded-full')
  })

  it('can be used as a card placeholder', () => {
    render(
      <div className="flex flex-col space-y-3" data-testid="card-skeleton">
        <Skeleton className="h-[125px] w-[250px] rounded-xl" data-testid="card-image" />
        <div className="space-y-2">
          <Skeleton className="h-4 w-[250px]" data-testid="card-title" />
          <Skeleton className="h-4 w-[200px]" data-testid="card-description" />
        </div>
      </div>
    )

    expect(screen.getByTestId('card-skeleton')).toBeInTheDocument()
    expect(screen.getByTestId('card-image')).toBeInTheDocument()
    expect(screen.getByTestId('card-title')).toBeInTheDocument()
    expect(screen.getByTestId('card-description')).toBeInTheDocument()
  })

  it('maintains animation class for pulse effect', () => {
    render(<Skeleton data-testid="skeleton" />)

    const skeleton = screen.getByTestId('skeleton')
    expect(skeleton).toHaveClass('animate-pulse')
  })

  it('does not have any child elements by default', () => {
    render(<Skeleton data-testid="skeleton" />)

    const skeleton = screen.getByTestId('skeleton')
    expect(skeleton.children.length).toBe(0)
  })

  it('renders children if provided', () => {
    render(
      <Skeleton data-testid="skeleton">
        <span>Hidden content</span>
      </Skeleton>
    )

    const skeleton = screen.getByTestId('skeleton')
    expect(skeleton.children.length).toBe(1)
    expect(screen.getByText('Hidden content')).toBeInTheDocument()
  })
})
