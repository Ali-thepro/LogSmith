import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createRef } from 'react'
import { Textarea } from '@/components/ui/textarea'

describe('Textarea', () => {
  it('renders a textarea element', () => {
    render(<Textarea />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toBeInTheDocument()
    expect(textarea.tagName).toBe('TEXTAREA')
  })

  it('applies default styling', () => {
    render(<Textarea />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveClass('flex', 'min-h-16', 'w-full', 'rounded-md', 'border')
  })

  it('accepts and applies custom className', () => {
    render(<Textarea className="custom-class" />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveClass('custom-class')
  })

  it('forwards ref to the textarea element', () => {
    const ref = createRef<HTMLTextAreaElement>()
    render(<Textarea ref={ref} />)

    expect(ref.current).toBeInstanceOf(HTMLTextAreaElement)
    expect(ref.current?.tagName).toBe('TEXTAREA')
  })

  it('accepts placeholder text', () => {
    render(<Textarea placeholder="Enter your message" />)

    const textarea = screen.getByPlaceholderText('Enter your message')
    expect(textarea).toBeInTheDocument()
  })

  it('handles disabled state', () => {
    render(<Textarea disabled />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toBeDisabled()
    expect(textarea).toHaveClass('disabled:cursor-not-allowed', 'disabled:opacity-50')
  })

  it('handles error state via aria-invalid', () => {
    render(<Textarea aria-invalid="true" />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveAttribute('aria-invalid', 'true')
  })

  it('handles user input', async () => {
    const user = userEvent.setup()
    render(<Textarea />)

    const textarea = screen.getByRole('textbox')
    await user.type(textarea, 'Hello World\nNew line')

    expect(textarea).toHaveValue('Hello World\nNew line')
  })

  it('calls onChange handler when value changes', async () => {
    const handleChange = vi.fn()
    const user = userEvent.setup()

    render(<Textarea onChange={handleChange} />)

    const textarea = screen.getByRole('textbox')
    await user.type(textarea, 'test')

    expect(handleChange).toHaveBeenCalled()
  })

  it('applies focus styles', () => {
    render(<Textarea />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveClass('outline-none', 'focus-visible:ring-[3px]')
  })

  it('accepts value prop for controlled textarea', () => {
    render(<Textarea value="controlled value" onChange={() => {}} />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveValue('controlled value')
  })

  it('accepts defaultValue prop for uncontrolled textarea', () => {
    render(<Textarea defaultValue="default value" />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveValue('default value')
  })

  it('accepts name and id attributes', () => {
    render(<Textarea name="message" id="message-input" />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveAttribute('name', 'message')
    expect(textarea).toHaveAttribute('id', 'message-input')
  })

  it('accepts required attribute', () => {
    render(<Textarea required />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toBeRequired()
  })

  it('accepts rows attribute', () => {
    render(<Textarea rows={10} />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveAttribute('rows', '10')
  })

  it('accepts cols attribute', () => {
    render(<Textarea cols={50} />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveAttribute('cols', '50')
  })

  it('accepts minLength and maxLength attributes', () => {
    render(<Textarea minLength={10} maxLength={500} />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveAttribute('minLength', '10')
    expect(textarea).toHaveAttribute('maxLength', '500')
  })

  it('accepts readOnly attribute', () => {
    render(<Textarea readOnly value="read only value" />)

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveAttribute('readOnly')
  })

  it('handles multiline input correctly', async () => {
    const user = userEvent.setup()
    render(<Textarea />)

    const textarea = screen.getByRole('textbox')
    await user.type(textarea, 'Line 1{Enter}Line 2{Enter}Line 3')

    expect(textarea).toHaveValue('Line 1\nLine 2\nLine 3')
  })
})
