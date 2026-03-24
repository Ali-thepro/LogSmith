import { z } from 'zod'

const channelSchema = z.object({
  type: z.literal('EMAIL'),
  target: z.string().email('Invalid email address'),
})

export const createAlertRuleSchema = z.object({
  name: z.string().min(1, 'Name is required').max(255),
  description: z.string().max(1000).optional(),
  type: z.enum(['THRESHOLD', 'SILENCE']),
  serviceId: z.string().uuid().optional().or(z.literal('')).or(z.literal('__all__')),
  query: z.string().min(1, 'Query is required'),
  threshold: z.number().int().min(0).optional(),
  windowSeconds: z.number().int().min(60, 'Min 60 seconds').max(86400, 'Max 24 hours'),
  cooldownSeconds: z.number().int().min(60, 'Min 60 seconds').max(86400, 'Max 24 hours'),
  channels: z.array(channelSchema).min(1, 'At least one email channel is required'),
}).refine(
  (data) =>
    data.type !== 'THRESHOLD' ||
    (typeof data.threshold === 'number' && data.threshold >= 0),
  { message: 'Threshold is required for THRESHOLD alerts', path: ['threshold'] }
)

export type CreateAlertRuleFormData = z.infer<typeof createAlertRuleSchema>
