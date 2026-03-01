import { z } from 'zod'

export const sampleLogsSchema = z.object({
  sampleLines: z
    .array(z.string().min(1, 'Line cannot be empty'))
    .min(1, 'At least 1 sample line is required')
    .max(50, 'Maximum 50 sample lines'),
})

export type SampleLogsFormData = z.infer<typeof sampleLogsSchema>

export const parserProfileSchema = z.object({
  name: z
    .string()
    .min(1, 'Name is required')
    .max(100, 'Name must be 100 characters or less'),
  format: z.enum(['JSON', 'GROK', 'REGEX']),
  timestampField: z.string().optional(),
  timestampFormat: z.string().optional(),
})

export type ParserProfileFormData = z.infer<typeof parserProfileSchema>

export const redactionRuleSchema = z.discriminatedUnion('type', [
  z.object({
    type: z.literal('BUILT_IN'),
    builtInType: z.enum(['EMAIL', 'IPV4', 'IPV6', 'CREDIT_CARD', 'SSN']),
    replacement: z.string().min(1, 'Replacement is required'),
    scope: z.enum(['GLOBAL', 'FIELD']),
    scopeFields: z.array(z.string()),
    enabled: z.boolean(),
  }),
  z.object({
    type: z.literal('CUSTOM'),
    pattern: z.string().min(1, 'Pattern is required for custom rules'),
    replacement: z.string().min(1, 'Replacement is required'),
    scope: z.enum(['GLOBAL', 'FIELD']),
    scopeFields: z.array(z.string()),
    enabled: z.boolean(),
  }),
])

export type RedactionRuleFormData = z.infer<typeof redactionRuleSchema>

export const createServiceSchema = z.object({
  name: z
    .string()
    .min(1, 'Service name is required')
    .max(100, 'Service name must be 100 characters or less'),
  description: z
    .string()
    .max(500, 'Description must be 500 characters or less')
    .optional(),
})

export type CreateServiceFormData = z.infer<typeof createServiceSchema>
