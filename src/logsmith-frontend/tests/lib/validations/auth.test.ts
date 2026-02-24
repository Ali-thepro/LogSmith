import { describe, it, expect } from 'vitest'
import { registerSchema } from '@/lib/validations/auth'

describe('registerSchema', () => {
  const validData = {
    email: 'test@example.com',
    password: 'password123',
    confirmPassword: 'password123',
    firstName: 'John',
    lastName: 'Doe',
    tenantName: 'My Organization',
  }

  it('accepts valid registration data', () => {
    const result = registerSchema.safeParse(validData)

    expect(result.success).toBe(true)
    if (result.success) {
      expect(result.data.email).toBe('test@example.com')
      expect(result.data.firstName).toBe('John')
      expect(result.data.lastName).toBe('Doe')
      expect(result.data.tenantName).toBe('My Organization')
    }
  })

  it('rejects mismatched passwords', () => {
    const invalidData = {
      ...validData,
      confirmPassword: 'different-password',
    }

    const result = registerSchema.safeParse(invalidData)

    expect(result.success).toBe(false)
    if (!result.success) {
      const confirmPasswordError = result.error.issues.find(
        (issue) => issue.path.includes('confirmPassword')
      )
      expect(confirmPasswordError?.message).toBe('Passwords do not match')
    }
  })

  it('rejects short tenant name', () => {
    const invalidData = {
      ...validData,
      tenantName: 'A',
    }

    const result = registerSchema.safeParse(invalidData)

    expect(result.success).toBe(false)
    if (!result.success) {
      const tenantNameError = result.error.issues.find(
        (issue) => issue.path.includes('tenantName')
      )
      expect(tenantNameError?.message).toBe('Organization name must be at least 2 characters')
    }
  })

  it('rejects long tenant name', () => {
    const invalidData = {
      ...validData,
      tenantName: 'A'.repeat(101),
    }

    const result = registerSchema.safeParse(invalidData)

    expect(result.success).toBe(false)
    if (!result.success) {
      const tenantNameError = result.error.issues.find(
        (issue) => issue.path.includes('tenantName')
      )
      expect(tenantNameError?.message).toBe('Organization name must be 100 characters or less')
    }
  })

  it('rejects missing first name', () => {
    const invalidData = {
      ...validData,
      firstName: '',
    }

    const result = registerSchema.safeParse(invalidData)

    expect(result.success).toBe(false)
    if (!result.success) {
      const firstNameError = result.error.issues.find(
        (issue) => issue.path.includes('firstName')
      )
      expect(firstNameError?.message).toBe('First name is required')
    }
  })

  it('rejects missing last name', () => {
    const invalidData = {
      ...validData,
      lastName: '',
    }

    const result = registerSchema.safeParse(invalidData)

    expect(result.success).toBe(false)
    if (!result.success) {
      const lastNameError = result.error.issues.find(
        (issue) => issue.path.includes('lastName')
      )
      expect(lastNameError?.message).toBe('Last name is required')
    }
  })

  it('rejects invalid email format', () => {
    const invalidData = {
      ...validData,
      email: 'invalid-email',
    }

    const result = registerSchema.safeParse(invalidData)

    expect(result.success).toBe(false)
    if (!result.success) {
      const emailError = result.error.issues.find(
        (issue) => issue.path.includes('email')
      )
      expect(emailError?.message).toBe('Invalid email address')
    }
  })

  it('rejects short password', () => {
    const invalidData = {
      ...validData,
      password: 'short',
      confirmPassword: 'short',
    }

    const result = registerSchema.safeParse(invalidData)

    expect(result.success).toBe(false)
    if (!result.success) {
      const passwordError = result.error.issues.find(
        (issue) => issue.path.includes('password')
      )
      expect(passwordError?.message).toBe('Password must be at least 8 characters')
    }
  })
})
