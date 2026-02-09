import { useFormContext, Controller } from 'react-hook-form'
import { Field, FieldLabel, FieldDescription, FieldError } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'

export interface FormFieldProps {
  name: string
  label: string
  description?: string
  type?: 'text' | 'email' | 'password' | 'textarea'
  placeholder?: string
  required?: boolean
}

export function FormField({
  name,
  label,
  description,
  type = 'text',
  placeholder,
  required = false,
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
