import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createRef } from 'react'
import { Input } from '@/components/ui/input'

describe('Input', () => {
  it('renders an input element', () => {
    render(<Input />)

    const input = screen.getByRole('textbox')
    expect(input).toBeInTheDocument()
  })

  it('applies default styling', () => {
    render(<Input />)

    const input = screen.getByRole('textbox')
    expect(input).toHaveClass('h-9', 'w-full', 'rounded-md', 'border')
  })

  it('accepts and applies custom className', () => {
    render(<Input className="custom-class" />)

    const input = screen.getByRole('textbox')
    expect(input).toHaveClass('custom-class')
  })

  it('forwards ref to the input element', () => {
    const ref = createRef<HTMLInputElement>()
    render(<Input ref={ref} />)

    expect(ref.current).toBeInstanceOf(HTMLInputElement)
    expect(ref.current?.tagName).toBe('INPUT')
  })

  it('accepts different input types', () => {
    const { rerender } = render(<Input type="email" />)

    let input = screen.getByRole('textbox')
    expect(input).toHaveAttribute('type', 'email')

    rerender(<Input type="password" />)
    input = document.querySelector('input') as HTMLInputElement
    expect(input).toHaveAttribute('type', 'password')

    rerender(<Input type="number" />)
    input = screen.getByRole('spinbutton')
    expect(input).toHaveAttribute('type', 'number')
  })

  it('accepts placeholder text', () => {
    render(<Input placeholder="Enter your email" />)

    const input = screen.getByPlaceholderText('Enter your email')
    expect(input).toBeInTheDocument()
  })

  it('handles disabled state', () => {
    render(<Input disabled />)

    const input = screen.getByRole('textbox')
    expect(input).toBeDisabled()
    expect(input).toHaveClass('disabled:cursor-not-allowed', 'disabled:opacity-50')
  })

  it('handles error state via aria-invalid', () => {
    render(<Input aria-invalid="true" />)

    const input = screen.getByRole('textbox')
    expect(input).toHaveAttribute('aria-invalid', 'true')
  })

  it('handles user input', async () => {
    const user = userEvent.setup()
    render(<Input />)

    const input = screen.getByRole('textbox')
    await user.type(input, 'Hello World')

    expect(input).toHaveValue('Hello World')
  })

  it('calls onChange handler when value changes', async () => {
    const handleChange = vi.fn()
    const user = userEvent.setup()

    render(<Input onChange={handleChange} />)

    const input = screen.getByRole('textbox')
    await user.type(input, 'test')

    expect(handleChange).toHaveBeenCalled()
  })

  it('applies focus styles', () => {
    render(<Input />)

    const input = screen.getByRole('textbox')
    expect(input).toHaveClass('outline-none', 'focus-visible:ring-[3px]')
  })

  it('accepts value prop for controlled input', () => {
    render(<Input value="controlled value" onChange={() => {}} />)

    const input = screen.getByRole('textbox')
    expect(input).toHaveValue('controlled value')
  })

  it('accepts defaultValue prop for uncontrolled input', () => {
    render(<Input defaultValue="default value" />)

    const input = screen.getByRole('textbox')
    expect(input).toHaveValue('default value')
  })

  it('accepts name and id attributes', () => {
    render(<Input name="email" id="email-input" />)

    const input = screen.getByRole('textbox')
    expect(input).toHaveAttribute('name', 'email')
    expect(input).toHaveAttribute('id', 'email-input')
  })

  it('accepts required attribute', () => {
    render(<Input required />)

    const input = screen.getByRole('textbox')
    expect(input).toBeRequired()
  })

  it('accepts minLength and maxLength attributes', () => {
    render(<Input minLength={3} maxLength={10} />)

    const input = screen.getByRole('textbox')
    expect(input).toHaveAttribute('minLength', '3')
    expect(input).toHaveAttribute('maxLength', '10')
  })

  it('accepts readOnly attribute', () => {
    render(<Input readOnly value="read only value" />)

    const input = screen.getByRole('textbox')
    expect(input).toHaveAttribute('readOnly')
  })

  it('has file input type variant', () => {
    render(<Input type="file" />)

    const input = document.querySelector('input[type="file"]')
    expect(input).toBeInTheDocument()
  })
})
