import { describe, it, expect } from 'vitest'
import { render, screen, within } from '@testing-library/react'
import {
  FieldSet,
  Field,
  FieldLabel,
  FieldDescription,
  FieldError,
  FieldContent,
} from '@/components/ui/field'

describe('FieldSet', () => {
  it('renders as fieldset element', () => {
    render(<FieldSet data-testid="field-set">Content</FieldSet>)

    const fieldset = screen.getByTestId('field-set')
    expect(fieldset.tagName).toBe('FIELDSET')
  })

  it('applies data-slot attribute', () => {
    render(<FieldSet data-testid="field-set">Content</FieldSet>)

    const fieldset = screen.getByTestId('field-set')
    expect(fieldset).toHaveAttribute('data-slot', 'field-set')
  })

  it('merges custom className', () => {
    render(
      <FieldSet data-testid="field-set" className="custom-class">
        Content
      </FieldSet>
    )

    const fieldset = screen.getByTestId('field-set')
    expect(fieldset).toHaveClass('custom-class')
    expect(fieldset).toHaveClass('flex', 'flex-col')
  })

  it('renders children correctly', () => {
    render(
      <FieldSet>
        <div data-testid="child">Child content</div>
      </FieldSet>
    )

    expect(screen.getByTestId('child')).toBeInTheDocument()
  })

  it('passes additional props', () => {
    render(
      <FieldSet data-testid="field-set" disabled>
        Content
      </FieldSet>
    )

    const fieldset = screen.getByTestId('field-set')
    expect(fieldset).toBeDisabled()
  })
})

describe('Field', () => {
  it('renders as div with role="group"', () => {
    render(<Field data-testid="field">Content</Field>)

    const field = screen.getByTestId('field')
    expect(field.tagName).toBe('DIV')
    expect(field).toHaveAttribute('role', 'group')
  })

  it('applies data-slot attribute', () => {
    render(<Field data-testid="field">Content</Field>)

    const field = screen.getByTestId('field')
    expect(field).toHaveAttribute('data-slot', 'field')
  })

  it('defaults to vertical orientation', () => {
    render(<Field data-testid="field">Content</Field>)

    const field = screen.getByTestId('field')
    expect(field).toHaveAttribute('data-orientation', 'vertical')
    expect(field).toHaveClass('flex-col')
  })

  it('applies horizontal orientation classes', () => {
    render(
      <Field data-testid="field" orientation="horizontal">
        Content
      </Field>
    )

    const field = screen.getByTestId('field')
    expect(field).toHaveAttribute('data-orientation', 'horizontal')
    expect(field).toHaveClass('flex-row', 'items-center')
  })

  it('applies responsive orientation classes', () => {
    render(
      <Field data-testid="field" orientation="responsive">
        Content
      </Field>
    )

    const field = screen.getByTestId('field')
    expect(field).toHaveAttribute('data-orientation', 'responsive')
    expect(field).toHaveClass('flex-col')
  })

  it('sets data-invalid when error present', () => {
    render(
      <Field data-testid="field" data-invalid="true">
        Content
      </Field>
    )

    const field = screen.getByTestId('field')
    expect(field).toHaveAttribute('data-invalid', 'true')
  })

  it('merges custom className', () => {
    render(
      <Field data-testid="field" className="custom-class">
        Content
      </Field>
    )

    const field = screen.getByTestId('field')
    expect(field).toHaveClass('custom-class')
    expect(field).toHaveClass('flex', 'w-full', 'gap-3')
  })

  it('renders children correctly', () => {
    render(
      <Field>
        <div data-testid="child">Child content</div>
      </Field>
    )

    expect(screen.getByTestId('child')).toBeInTheDocument()
  })
})

describe('FieldLabel', () => {
  it('renders with data-slot attribute', () => {
    render(<FieldLabel data-testid="field-label">Label Text</FieldLabel>)

    const label = screen.getByTestId('field-label')
    expect(label).toHaveAttribute('data-slot', 'field-label')
  })

  it('passes props to Label component', () => {
    render(<FieldLabel htmlFor="my-input">Label Text</FieldLabel>)

    const label = screen.getByText('Label Text')
    expect(label).toHaveAttribute('for', 'my-input')
  })

  it('merges custom className', () => {
    render(
      <FieldLabel data-testid="field-label" className="custom-class">
        Label Text
      </FieldLabel>
    )

    const label = screen.getByTestId('field-label')
    expect(label).toHaveClass('custom-class')
  })

  it('renders children correctly', () => {
    render(
      <FieldLabel>
        <span data-testid="child">Child content</span>
      </FieldLabel>
    )

    expect(screen.getByTestId('child')).toBeInTheDocument()
  })

  it('renders as label element through Label component', () => {
    render(<FieldLabel data-testid="field-label">Label Text</FieldLabel>)

    const label = screen.getByTestId('field-label')
    expect(label.tagName).toBe('LABEL')
  })

  it('keeps foreground text color (not destructive) even with data-invalid', () => {
    render(
      <Field data-invalid="true">
        <FieldLabel data-testid="field-label">Label Text</FieldLabel>
      </Field>
    )

    const label = screen.getByTestId('field-label')
    expect(label).toHaveClass('text-foreground')
    expect(label).not.toHaveClass('text-destructive')
  })
})

describe('FieldDescription', () => {
  it('renders as p element', () => {
    render(<FieldDescription data-testid="field-desc">Help text</FieldDescription>)

    const desc = screen.getByTestId('field-desc')
    expect(desc.tagName).toBe('P')
  })

  it('applies data-slot attribute', () => {
    render(<FieldDescription data-testid="field-desc">Help text</FieldDescription>)

    const desc = screen.getByTestId('field-desc')
    expect(desc).toHaveAttribute('data-slot', 'field-description')
  })

  it('renders children', () => {
    render(
      <FieldDescription>
        <span data-testid="child">Description content</span>
      </FieldDescription>
    )

    expect(screen.getByTestId('child')).toBeInTheDocument()
  })

  it('applies muted text styling', () => {
    render(<FieldDescription data-testid="field-desc">Help text</FieldDescription>)

    const desc = screen.getByTestId('field-desc')
    expect(desc).toHaveClass('text-muted-foreground', 'text-sm')
  })

  it('merges custom className', () => {
    render(
      <FieldDescription data-testid="field-desc" className="custom-class">
        Help text
      </FieldDescription>
    )

    const desc = screen.getByTestId('field-desc')
    expect(desc).toHaveClass('custom-class')
    expect(desc).toHaveClass('text-muted-foreground')
  })
})

describe('FieldError', () => {
  it('renders error content within alert span when children provided', () => {
    render(<FieldError data-testid="field-error">Error message</FieldError>)

    const error = screen.getByTestId('field-error')
    expect(error.tagName).toBe('DIV')
    expect(error).toHaveAttribute('data-slot', 'field-error')
    expect(screen.getByRole('alert')).toHaveTextContent('Error message')
  })

  it('always renders container div for space reservation', () => {
    render(<FieldError data-testid="field-error" />)

    const error = screen.getByTestId('field-error')
    expect(error).toBeInTheDocument()
    expect(error).toHaveClass('min-h-5')
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('renders single error message from errors prop', () => {
    render(
      <FieldError
        data-testid="field-error"
        errors={[{ message: 'Single error' }]}
      />
    )

    expect(screen.getByRole('alert')).toHaveTextContent('Single error')
  })

  it('renders multiple error messages as list', () => {
    render(
      <FieldError
        data-testid="field-error"
        errors={[{ message: 'Error 1' }, { message: 'Error 2' }]}
      />
    )

    const alert = screen.getByRole('alert')
    const list = within(alert).getByRole('list')
    expect(list).toBeInTheDocument()

    const items = within(list).getAllByRole('listitem')
    expect(items).toHaveLength(2)
    expect(items[0]).toHaveTextContent('Error 1')
    expect(items[1]).toHaveTextContent('Error 2')
  })

  it('deduplicates error messages', () => {
    render(
      <FieldError
        data-testid="field-error"
        errors={[
          { message: 'Duplicate error' },
          { message: 'Duplicate error' },
          { message: 'Unique error' },
        ]}
      />
    )

    const alert = screen.getByRole('alert')
    const list = within(alert).getByRole('list')
    const items = within(list).getAllByRole('listitem')

    expect(items).toHaveLength(2)
    expect(items[0]).toHaveTextContent('Duplicate error')
    expect(items[1]).toHaveTextContent('Unique error')
  })

  it('renders no alert when errors is empty', () => {
    render(<FieldError data-testid="field-error" errors={[]} />)

    const container = screen.getByTestId('field-error')
    expect(container).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('renders no alert when errors is undefined', () => {
    render(<FieldError data-testid="field-error" errors={undefined} />)

    const container = screen.getByTestId('field-error')
    expect(container).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('prefers children over errors prop', () => {
    render(
      <FieldError
        data-testid="field-error"
        errors={[{ message: 'Error from prop' }]}
      >
        Error from children
      </FieldError>
    )

    expect(screen.getByRole('alert')).toHaveTextContent('Error from children')
    expect(screen.queryByText('Error from prop')).not.toBeInTheDocument()
  })

  it('applies destructive text styling on alert span', () => {
    render(<FieldError data-testid="field-error">Error message</FieldError>)

    const alert = screen.getByRole('alert')
    expect(alert).toHaveClass('text-destructive')
  })

  it('merges custom className on container', () => {
    render(
      <FieldError data-testid="field-error" className="custom-class">
        Error message
      </FieldError>
    )

    const error = screen.getByTestId('field-error')
    expect(error).toHaveClass('custom-class')
    expect(error).toHaveClass('min-h-5')
  })

  it('handles errors with undefined messages', () => {
    render(
      <FieldError
        data-testid="field-error"
        errors={[{ message: 'Valid error' }, { message: undefined }, {}]}
      />
    )

    expect(screen.getByRole('alert')).toHaveTextContent('Valid error')
  })
})

describe('FieldContent', () => {
  it('renders as div element', () => {
    render(<FieldContent data-testid="field-content">Content</FieldContent>)

    const content = screen.getByTestId('field-content')
    expect(content.tagName).toBe('DIV')
  })

  it('applies data-slot attribute', () => {
    render(<FieldContent data-testid="field-content">Content</FieldContent>)

    const content = screen.getByTestId('field-content')
    expect(content).toHaveAttribute('data-slot', 'field-content')
  })

  it('renders children correctly', () => {
    render(
      <FieldContent>
        <div data-testid="child">Child content</div>
      </FieldContent>
    )

    expect(screen.getByTestId('child')).toBeInTheDocument()
  })

  it('merges custom className', () => {
    render(
      <FieldContent data-testid="field-content" className="custom-class">
        Content
      </FieldContent>
    )

    const content = screen.getByTestId('field-content')
    expect(content).toHaveClass('custom-class')
    expect(content).toHaveClass('flex', 'flex-col', 'flex-1')
  })
})

describe('Field Integration', () => {
  it('renders complete field with all components', () => {
    render(
      <Field data-testid="field">
        <FieldLabel htmlFor="email">Email</FieldLabel>
        <FieldContent>
          <input id="email" type="email" data-testid="input" />
          <FieldDescription>Enter your email address</FieldDescription>
          <FieldError errors={[{ message: 'Invalid email' }]} />
        </FieldContent>
      </Field>
    )

    expect(screen.getByTestId('field')).toBeInTheDocument()
    expect(screen.getByText('Email')).toBeInTheDocument()
    expect(screen.getByTestId('input')).toBeInTheDocument()
    expect(screen.getByText('Enter your email address')).toBeInTheDocument()
    expect(screen.getByText('Invalid email')).toBeInTheDocument()
  })

  it('renders FieldSet with multiple Fields', () => {
    render(
      <FieldSet data-testid="fieldset">
        <Field>
          <FieldLabel>First Name</FieldLabel>
          <input type="text" />
        </Field>
        <Field>
          <FieldLabel>Last Name</FieldLabel>
          <input type="text" />
        </Field>
      </FieldSet>
    )

    const fieldset = screen.getByTestId('fieldset')
    const fields = fieldset.querySelectorAll('[data-slot="field"]')

    expect(fields).toHaveLength(2)
    expect(screen.getByText('First Name')).toBeInTheDocument()
    expect(screen.getByText('Last Name')).toBeInTheDocument()
  })
})
