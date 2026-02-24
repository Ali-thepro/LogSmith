import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { createRef } from 'react'
import {
  Card,
  CardHeader,
  CardTitle,
  CardDescription,
  CardContent,
  CardFooter,
} from '@/components/ui/card'

describe('Card', () => {
  it('renders a card element', () => {
    render(<Card data-testid="card">Card content</Card>)

    const card = screen.getByTestId('card')
    expect(card).toBeInTheDocument()
  })

  it('applies default styling', () => {
    render(<Card data-testid="card">Card content</Card>)

    const card = screen.getByTestId('card')
    expect(card).toHaveClass('rounded-xl', 'border', 'bg-card', 'text-card-foreground', 'shadow-sm')
  })

  it('accepts and applies custom className', () => {
    render(<Card className="custom-class" data-testid="card">Card content</Card>)

    const card = screen.getByTestId('card')
    expect(card).toHaveClass('custom-class')
  })

  it('forwards ref to the card element', () => {
    const ref = createRef<HTMLDivElement>()
    render(<Card ref={ref}>Card content</Card>)

    expect(ref.current).toBeInstanceOf(HTMLDivElement)
  })

  it('has data-slot attribute for styling', () => {
    render(<Card data-testid="card">Card content</Card>)

    const card = screen.getByTestId('card')
    expect(card).toHaveAttribute('data-slot', 'card')
  })
})

describe('CardHeader', () => {
  it('renders a card header element', () => {
    render(<CardHeader data-testid="header">Header content</CardHeader>)

    const header = screen.getByTestId('header')
    expect(header).toBeInTheDocument()
  })

  it('applies default styling', () => {
    render(<CardHeader data-testid="header">Header content</CardHeader>)

    const header = screen.getByTestId('header')
    expect(header).toHaveClass('grid', 'auto-rows-min', 'gap-2', 'px-6')
  })

  it('accepts and applies custom className', () => {
    render(<CardHeader className="custom-header" data-testid="header">Header content</CardHeader>)

    const header = screen.getByTestId('header')
    expect(header).toHaveClass('custom-header')
  })

  it('forwards ref', () => {
    const ref = createRef<HTMLDivElement>()
    render(<CardHeader ref={ref}>Header content</CardHeader>)

    expect(ref.current).toBeInstanceOf(HTMLDivElement)
  })

  it('has data-slot attribute', () => {
    render(<CardHeader data-testid="header">Header content</CardHeader>)

    const header = screen.getByTestId('header')
    expect(header).toHaveAttribute('data-slot', 'card-header')
  })
})

describe('CardTitle', () => {
  it('renders a card title element', () => {
    render(<CardTitle>Card Title</CardTitle>)

    const title = screen.getByText('Card Title')
    expect(title).toBeInTheDocument()
  })

  it('renders as a div element', () => {
    render(<CardTitle data-testid="title">Card Title</CardTitle>)

    const title = screen.getByTestId('title')
    expect(title.tagName).toBe('DIV')
  })

  it('applies default styling', () => {
    render(<CardTitle data-testid="title">Card Title</CardTitle>)

    const title = screen.getByTestId('title')
    expect(title).toHaveClass('font-semibold', 'leading-none')
  })

  it('accepts and applies custom className', () => {
    render(<CardTitle className="custom-title" data-testid="title">Card Title</CardTitle>)

    const title = screen.getByTestId('title')
    expect(title).toHaveClass('custom-title')
  })

  it('forwards ref', () => {
    const ref = createRef<HTMLDivElement>()
    render(<CardTitle ref={ref}>Card Title</CardTitle>)

    expect(ref.current).toBeInstanceOf(HTMLDivElement)
  })

  it('has data-slot attribute', () => {
    render(<CardTitle data-testid="title">Card Title</CardTitle>)

    const title = screen.getByTestId('title')
    expect(title).toHaveAttribute('data-slot', 'card-title')
  })
})

describe('CardDescription', () => {
  it('renders a card description element', () => {
    render(<CardDescription>Card Description</CardDescription>)

    const description = screen.getByText('Card Description')
    expect(description).toBeInTheDocument()
  })

  it('applies default styling', () => {
    render(<CardDescription data-testid="description">Card Description</CardDescription>)

    const description = screen.getByTestId('description')
    expect(description).toHaveClass('text-sm', 'text-muted-foreground')
  })

  it('accepts and applies custom className', () => {
    render(
      <CardDescription className="custom-description" data-testid="description">
        Card Description
      </CardDescription>
    )

    const description = screen.getByTestId('description')
    expect(description).toHaveClass('custom-description')
  })

  it('forwards ref', () => {
    const ref = createRef<HTMLDivElement>()
    render(<CardDescription ref={ref}>Card Description</CardDescription>)

    expect(ref.current).toBeInstanceOf(HTMLDivElement)
  })

  it('has data-slot attribute', () => {
    render(<CardDescription data-testid="description">Card Description</CardDescription>)

    const description = screen.getByTestId('description')
    expect(description).toHaveAttribute('data-slot', 'card-description')
  })
})

describe('CardContent', () => {
  it('renders card content element', () => {
    render(<CardContent data-testid="content">Card Content</CardContent>)

    const content = screen.getByTestId('content')
    expect(content).toBeInTheDocument()
  })

  it('applies default styling', () => {
    render(<CardContent data-testid="content">Card Content</CardContent>)

    const content = screen.getByTestId('content')
    expect(content).toHaveClass('px-6')
  })

  it('accepts and applies custom className', () => {
    render(<CardContent className="custom-content" data-testid="content">Card Content</CardContent>)

    const content = screen.getByTestId('content')
    expect(content).toHaveClass('custom-content')
  })

  it('forwards ref', () => {
    const ref = createRef<HTMLDivElement>()
    render(<CardContent ref={ref}>Card Content</CardContent>)

    expect(ref.current).toBeInstanceOf(HTMLDivElement)
  })

  it('has data-slot attribute', () => {
    render(<CardContent data-testid="content">Card Content</CardContent>)

    const content = screen.getByTestId('content')
    expect(content).toHaveAttribute('data-slot', 'card-content')
  })
})

describe('CardFooter', () => {
  it('renders card footer element', () => {
    render(<CardFooter data-testid="footer">Card Footer</CardFooter>)

    const footer = screen.getByTestId('footer')
    expect(footer).toBeInTheDocument()
  })

  it('applies default styling', () => {
    render(<CardFooter data-testid="footer">Card Footer</CardFooter>)

    const footer = screen.getByTestId('footer')
    expect(footer).toHaveClass('flex', 'items-center', 'px-6')
  })

  it('accepts and applies custom className', () => {
    render(<CardFooter className="custom-footer" data-testid="footer">Card Footer</CardFooter>)

    const footer = screen.getByTestId('footer')
    expect(footer).toHaveClass('custom-footer')
  })

  it('forwards ref', () => {
    const ref = createRef<HTMLDivElement>()
    render(<CardFooter ref={ref}>Card Footer</CardFooter>)

    expect(ref.current).toBeInstanceOf(HTMLDivElement)
  })

  it('has data-slot attribute', () => {
    render(<CardFooter data-testid="footer">Card Footer</CardFooter>)

    const footer = screen.getByTestId('footer')
    expect(footer).toHaveAttribute('data-slot', 'card-footer')
  })
})

describe('Card composition', () => {
  it('renders a complete card with all subcomponents', () => {
    render(
      <Card data-testid="card">
        <CardHeader data-testid="header">
          <CardTitle>Test Title</CardTitle>
          <CardDescription>Test Description</CardDescription>
        </CardHeader>
        <CardContent data-testid="content">
          <p>Main content goes here</p>
        </CardContent>
        <CardFooter data-testid="footer">
          <button>Action</button>
        </CardFooter>
      </Card>
    )

    expect(screen.getByTestId('card')).toBeInTheDocument()
    expect(screen.getByTestId('header')).toBeInTheDocument()
    expect(screen.getByText('Test Title')).toBeInTheDocument()
    expect(screen.getByText('Test Description')).toBeInTheDocument()
    expect(screen.getByTestId('content')).toBeInTheDocument()
    expect(screen.getByText('Main content goes here')).toBeInTheDocument()
    expect(screen.getByTestId('footer')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Action' })).toBeInTheDocument()
  })
})
