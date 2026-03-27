import { describe, it, expect } from 'vitest'
import { createRoleSchema, updateRoleSchema } from '@/lib/validations/role'

describe('createRoleSchema', () => {
  it('validates a valid payload', () => {
    const input = {
      name: 'Admin',
      description: 'Full access role',
      permissionNames: ['tenant:read', 'tenant:update'],
    }

    const result = createRoleSchema.safeParse(input)

    expect(result.success).toBe(true)
  })

  it('fails when name is empty', () => {
    const input = {
      name: '',
      permissionNames: ['tenant:read'],
    }

    const result = createRoleSchema.safeParse(input)

    expect(result.success).toBe(false)
    if (!result.success) {
      const nameError = result.error.issues.find((issue) => issue.path.includes('name'))
      expect(nameError).toBeDefined()
    }
  })

  it('fails when name exceeds 100 characters', () => {
    const input = {
      name: 'A'.repeat(101),
      permissionNames: ['tenant:read'],
    }

    const result = createRoleSchema.safeParse(input)

    expect(result.success).toBe(false)
    if (!result.success) {
      const nameError = result.error.issues.find((issue) => issue.path.includes('name'))
      expect(nameError).toBeDefined()
    }
  })

  it('fails when permissionNames is an empty array', () => {
    const input = {
      name: 'Admin',
      permissionNames: [],
    }

    const result = createRoleSchema.safeParse(input)

    expect(result.success).toBe(false)
    if (!result.success) {
      const permError = result.error.issues.find((issue) =>
        issue.path.includes('permissionNames')
      )
      expect(permError).toBeDefined()
    }
  })

  it('description is optional and valid without it', () => {
    const input = {
      name: 'Viewer',
      permissionNames: ['tenant:read'],
    }

    const result = createRoleSchema.safeParse(input)

    expect(result.success).toBe(true)
    if (result.success) {
      expect(result.data.description).toBeUndefined()
    }
  })

  it('accepts a valid name of exactly 100 characters', () => {
    const input = {
      name: 'A'.repeat(100),
      permissionNames: ['tenant:read'],
    }

    const result = createRoleSchema.safeParse(input)

    expect(result.success).toBe(true)
  })

  it('fails when description exceeds 500 characters', () => {
    const input = {
      name: 'Admin',
      description: 'D'.repeat(501),
      permissionNames: ['tenant:read'],
    }

    const result = createRoleSchema.safeParse(input)

    expect(result.success).toBe(false)
    if (!result.success) {
      const descError = result.error.issues.find((issue) =>
        issue.path.includes('description')
      )
      expect(descError).toBeDefined()
    }
  })
})

describe('updateRoleSchema', () => {
  it('validates a valid payload with all fields', () => {
    const input = {
      name: 'Updated Admin',
      description: 'Updated description',
    }

    const result = updateRoleSchema.safeParse(input)

    expect(result.success).toBe(true)
  })

  it('all fields are optional - validates an empty object', () => {
    const result = updateRoleSchema.safeParse({})

    expect(result.success).toBe(true)
  })

  it('validates with only name provided', () => {
    const result = updateRoleSchema.safeParse({ name: 'New Name' })

    expect(result.success).toBe(true)
  })

  it('validates with only description provided', () => {
    const result = updateRoleSchema.safeParse({ description: 'Updated description' })

    expect(result.success).toBe(true)
  })

  it('fails when name is an empty string', () => {
    const input = { name: '' }

    const result = updateRoleSchema.safeParse(input)

    expect(result.success).toBe(false)
    if (!result.success) {
      const nameError = result.error.issues.find((issue) => issue.path.includes('name'))
      expect(nameError).toBeDefined()
    }
  })

  it('fails when name exceeds 100 characters', () => {
    const input = { name: 'A'.repeat(101) }

    const result = updateRoleSchema.safeParse(input)

    expect(result.success).toBe(false)
  })

  it('fails when description exceeds 500 characters', () => {
    const input = { description: 'D'.repeat(501) }

    const result = updateRoleSchema.safeParse(input)

    expect(result.success).toBe(false)
  })
})
