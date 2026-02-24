import { describe, it, expect, vi } from 'vitest'
import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders } from '../../test-utils'
import { FormProvider, useForm } from 'react-hook-form'
import { FormField } from '@/components/forms/FormField'
import { useEffect, type ReactNode } from 'react'

// Wrapper component to provide form context
function FormWrapper({
  children,
  defaultValues = {},
}: {
  children: ReactNode
  defaultValues?: Record<string, unknown>
}) {
  const methods = useForm({
    defaultValues,
  })

  return <FormProvider {...methods}>{children}</FormProvider>
}

// Wrapper with pre-set errors (uses useEffect to avoid render loop)
function FormWrapperWithErrors({
  children,
  defaultValues = {},
  errors = {},
}: {
  children: ReactNode
  defaultValues?: Record<string, unknown>
  errors: Record<string, { message: string }>
}) {
  const methods = useForm({
    defaultValues,
  })

  useEffect(() => {
    Object.entries(errors).forEach(([field, error]) => {
      methods.setError(field, error)
    })
  }, [methods, errors])

  return <FormProvider {...methods}>{children}</FormProvider>
}

describe('FormField', () => {
  it('renders label with field name', () => {
    renderWithProviders(
      <FormWrapper>
        <FormField name="email" label="Email Address" />
      </FormWrapper>
    )

    expect(screen.getByText('Email Address')).toBeInTheDocument()
  })

  it('renders input when type is text', () => {
    renderWithProviders(
      <FormWrapper>
        <FormField name="username" label="Username" type="text" />
      </FormWrapper>
    )

    const input = screen.getByRole('textbox')
    expect(input).toBeInTheDocument()
    expect(input.tagName).toBe('INPUT')
  })

  it('renders textarea when type is textarea', () => {
    renderWithProviders(
      <FormWrapper>
        <FormField name="description" label="Description" type="textarea" />
      </FormWrapper>
    )

    const textarea = screen.getByRole('textbox')
    expect(textarea).toBeInTheDocument()
    expect(textarea.tagName).toBe('TEXTAREA')
  })

  it('renders description when provided', () => {
    renderWithProviders(
      <FormWrapper>
        <FormField
          name="email"
          label="Email"
          description="We will never share your email"
        />
      </FormWrapper>
    )

    expect(screen.getByText('We will never share your email')).toBeInTheDocument()
  })

  it('shows error message from form state', async () => {
    renderWithProviders(
      <FormWrapperWithErrors errors={{ email: { message: 'Email is required' } }}>
        <FormField name="email" label="Email" />
      </FormWrapperWithErrors>
    )

    expect(await screen.findByRole('alert')).toHaveTextContent('Email is required')
  })

  it('marks field as invalid when has error', async () => {
    renderWithProviders(
      <FormWrapperWithErrors errors={{ email: { message: 'Invalid email' } }}>
        <FormField name="email" label="Email" />
      </FormWrapperWithErrors>
    )

    const field = await screen.findByRole('group')
    expect(field).toHaveAttribute('data-invalid', 'true')
  })

  it('marks as required when required prop is true', () => {
    renderWithProviders(
      <FormWrapper>
        <FormField name="email" label="Email" required />
      </FormWrapper>
    )

    const input = screen.getByRole('textbox')
    expect(input).toBeRequired()
  })

  it('does not mark as required when required prop is false', () => {
    renderWithProviders(
      <FormWrapper>
        <FormField name="email" label="Email" required={false} />
      </FormWrapper>
    )

    const input = screen.getByRole('textbox')
    expect(input).not.toBeRequired()
  })

  it('renders placeholder when provided', () => {
    renderWithProviders(
      <FormWrapper>
        <FormField name="email" label="Email" placeholder="Enter your email" />
      </FormWrapper>
    )

    expect(screen.getByPlaceholderText('Enter your email')).toBeInTheDocument()
  })

  it('renders email input type correctly', () => {
    renderWithProviders(
      <FormWrapper>
        <FormField name="email" label="Email" type="email" />
      </FormWrapper>
    )

    const input = screen.getByRole('textbox')
    expect(input).toHaveAttribute('type', 'email')
  })

  it('renders password input type correctly', () => {
    renderWithProviders(
      <FormWrapper>
        <FormField name="password" label="Password" type="password" />
      </FormWrapper>
    )

    // Password inputs don't have a textbox role for security reasons
    const input = screen.getByLabelText('Password')
    expect(input).toHaveAttribute('type', 'password')
  })

  it('updates form value on input change', async () => {
    const user = userEvent.setup()
    const onSubmit = vi.fn()

    function TestForm() {
      const methods = useForm({
        defaultValues: { email: '' },
      })

      return (
        <FormProvider {...methods}>
          <form onSubmit={methods.handleSubmit(onSubmit)}>
            <FormField name="email" label="Email" />
            <button type="submit">Submit</button>
          </form>
        </FormProvider>
      )
    }

    renderWithProviders(<TestForm />)

    const input = screen.getByRole('textbox')
    await user.type(input, 'test@example.com')

    const submitButton = screen.getByRole('button', { name: /submit/i })
    await user.click(submitButton)

    expect(onSubmit).toHaveBeenCalledWith(
      expect.objectContaining({ email: 'test@example.com' }),
      expect.anything()
    )
  })

  it('connects field to form context correctly', () => {
    function TestForm() {
      const methods = useForm({
        defaultValues: { username: 'initial-value' },
      })

      return (
        <FormProvider {...methods}>
          <FormField name="username" label="Username" />
        </FormProvider>
      )
    }

    renderWithProviders(<TestForm />)

    const input = screen.getByRole('textbox')
    expect(input).toHaveValue('initial-value')
  })

  it('does not show error message when field is valid', () => {
    renderWithProviders(
      <FormWrapper>
        <FormField name="email" label="Email" />
      </FormWrapper>
    )

    // FieldError container always renders for space reservation, but no alert content
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })
})
