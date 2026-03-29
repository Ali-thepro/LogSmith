import { useFormContext, Controller } from 'react-hook-form'
import { Field, FieldLabel, FieldDescription, FieldError } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'

export interface FormFieldProps {
  name: string
  label: string
  description?: string
  type?: 'text' | 'email' | 'password' | 'number' | 'textarea'
  placeholder?: string
  required?: boolean
  min?: number
  max?: number
}

export function FormField({
  name,
  label,
  description,
  type = 'text',
  placeholder,
  required = false,
  min,
  max,
}: FormFieldProps) {
  const {
    control,
    formState: { errors },
  } = useFormContext()

  const fieldError = errors[name]
  const hasError = Boolean(fieldError)

  return (
    <Field data-invalid={hasError}>
      <FieldLabel htmlFor={name}>{label}</FieldLabel>
      {description && <FieldDescription>{description}</FieldDescription>}
      <Controller
        name={name}
        control={control}
        render={({ field }) => {
          if (type === 'textarea') {
            return (
              <Textarea
                id={name}
                placeholder={placeholder}
                required={required}
                aria-invalid={hasError}
                {...field}
              />
            )
          }

          if (type === 'number') {
            return (
              <Input
                id={name}
                type="number"
                placeholder={placeholder}
                required={required}
                aria-invalid={hasError}
                min={min}
                max={max}
                {...field}
                value={field.value ?? ''}
                onChange={(e) => {
                  const val = e.target.value
                  field.onChange(val === '' ? undefined : Number(val))
                }}
              />
            )
          }

          return (
            <Input
              id={name}
              type={type}
              placeholder={placeholder}
              required={required}
              aria-invalid={hasError}
              {...field}
            />
          )
        }}
      />
      <FieldError>{fieldError ? String(fieldError.message) : undefined}</FieldError>
    </Field>
  )
}
