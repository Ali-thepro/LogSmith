import { z } from 'zod'

export const createTenantSchema = z.object({
  name: z.string()
    .min(1, 'Name is required')
    .min(2, 'Name must be at least 2 characters')
    .max(100, 'Name must be 100 characters or less'),
  domains: z.array(z.string()).optional(),
})

export type CreateTenantFormData = z.infer<typeof createTenantSchema>

export const updateTenantSchema = z.object({
  name: z.string().min(2, 'Name must be at least 2 characters').max(100, 'Name must be 100 characters or less').optional(),
  hotRetentionDays: z.number().int().min(1).max(365).optional(),
  coldRetentionDays: z.number().int().min(1).max(3650).optional(),
  domains: z.array(z.string()).optional(),
})

export const inviteUserSchema = z.object({
  email: z.email('Please enter a valid email address'),
  redirectUri: z.string().optional(),
})

export type UpdateTenantFormData = z.infer<typeof updateTenantSchema>
export type InviteUserFormData = z.infer<typeof inviteUserSchema>
