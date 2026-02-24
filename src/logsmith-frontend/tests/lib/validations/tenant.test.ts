import { describe, it, expect } from 'vitest'
import { createTenantSchema } from '@/lib/validations/tenant'

describe('createTenantSchema', () => {
  it('accepts valid tenant data', () => {
    const validData = {
      name: 'My Organization',
      domains: ['example.com', 'example.org'],
    }

    const result = createTenantSchema.safeParse(validData)

    expect(result.success).toBe(true)
    if (result.success) {
      expect(result.data.name).toBe('My Organization')
      expect(result.data.domains).toEqual(['example.com', 'example.org'])
    }
  })

  it('accepts tenant without domains', () => {
    const validData = {
      name: 'My Organization',
    }

    const result = createTenantSchema.safeParse(validData)

    expect(result.success).toBe(true)
    if (result.success) {
      expect(result.data.name).toBe('My Organization')
      expect(result.data.domains).toBeUndefined()
    }
  })

  it('accepts tenant with empty domains array', () => {
    const validData = {
      name: 'My Organization',
      domains: [],
    }

    const result = createTenantSchema.safeParse(validData)

    expect(result.success).toBe(true)
    if (result.success) {
      expect(result.data.name).toBe('My Organization')
      expect(result.data.domains).toEqual([])
    }
  })

  it('rejects short name', () => {
    const invalidData = {
      name: 'A',
    }

    const result = createTenantSchema.safeParse(invalidData)

    expect(result.success).toBe(false)
    if (!result.success) {
      expect(result.error.issues[0].message).toBe('Name must be at least 2 characters')
    }
  })

  it('rejects long name', () => {
    const invalidData = {
      name: 'A'.repeat(101),
    }

    const result = createTenantSchema.safeParse(invalidData)

    expect(result.success).toBe(false)
    if (!result.success) {
      expect(result.error.issues[0].message).toBe('Name must be 100 characters or less')
    }
  })

  it('rejects empty name', () => {
    const invalidData = {
      name: '',
    }

    const result = createTenantSchema.safeParse(invalidData)

    expect(result.success).toBe(false)
  })

  it('rejects missing name', () => {
    const invalidData = {
      domains: ['example.com'],
    }

    const result = createTenantSchema.safeParse(invalidData)

    expect(result.success).toBe(false)
  })

  it('accepts exactly 2 character name (boundary)', () => {
    const validData = {
      name: 'AB',
    }

    const result = createTenantSchema.safeParse(validData)

    expect(result.success).toBe(true)
  })

  it('accepts exactly 100 character name (boundary)', () => {
    const validData = {
      name: 'A'.repeat(100),
    }

    const result = createTenantSchema.safeParse(validData)

    expect(result.success).toBe(true)
  })
})
