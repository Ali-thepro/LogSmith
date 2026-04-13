import { describe, expect, it } from 'vitest'
import {
  isRestoredIndexServiceId,
  parseRestoreServiceId,
  toRestoreServiceId,
} from '@/lib/logs/service-target'

describe('service-target helpers', () => {
  it('creates synthetic restore service IDs', () => {
    expect(toRestoreServiceId('abc-123')).toBe('restore:abc-123')
  })

  it('detects restored index IDs', () => {
    expect(isRestoredIndexServiceId('restore:job-1')).toBe(true)
    expect(isRestoredIndexServiceId('svc-1')).toBe(false)
    expect(isRestoredIndexServiceId(undefined)).toBe(false)
  })

  it('parses restore IDs', () => {
    expect(parseRestoreServiceId('restore:job-1')).toEqual({
      isRestore: true,
      jobId: 'job-1',
    })
    expect(parseRestoreServiceId('svc-1')).toEqual({ isRestore: false })
  })
})
