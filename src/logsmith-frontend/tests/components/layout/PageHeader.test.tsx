import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { PageHeader } from '@/components/layout/PageHeader'

describe('PageHeader', () => {
  it('renders title', () => {
    render(<PageHeader title="Dashboard" />)

    expect(screen.getByRole('heading', { name: 'Dashboard' })).toBeInTheDocument()
  })

  it('renders description when provided', () => {
    render(<PageHeader title="Dashboard" description="Overview of your workspace" />)

    expect(screen.getByText('Overview of your workspace')).toBeInTheDocument()
  })

  it('does not render description when not provided', () => {
    const { container } = render(<PageHeader title="Dashboard" />)

    expect(container.querySelector('.text-muted-foreground')).not.toBeInTheDocument()
  })

  it('renders children in actions area', () => {
    render(
      <PageHeader title="Dashboard">
        <button>Action</button>
      </PageHeader>
    )

    expect(screen.getByRole('button', { name: 'Action' })).toBeInTheDocument()
  })
})
