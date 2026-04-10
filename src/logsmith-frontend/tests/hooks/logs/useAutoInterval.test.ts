import { describe, it, expect } from 'vitest'
import { computeAutoInterval } from '@/hooks/logs/useAutoInterval'

const MINUTE = 60_000
const HOUR = 60 * MINUTE
const DAY = 24 * HOUR

describe('computeAutoInterval', () => {
  const now = Date.now()

  it('returns 10s for ranges <= 15 minutes', () => {
    expect(computeAutoInterval(now - 5 * MINUTE, now)).toBe('10s')
    expect(computeAutoInterval(now - 15 * MINUTE, now)).toBe('10s')
  })

  it('returns 30s for ranges <= 1 hour', () => {
    expect(computeAutoInterval(now - 20 * MINUTE, now)).toBe('30s')
    expect(computeAutoInterval(now - 1 * HOUR, now)).toBe('30s')
  })

  it('returns 5m for ranges <= 6 hours', () => {
    expect(computeAutoInterval(now - 2 * HOUR, now)).toBe('5m')
    expect(computeAutoInterval(now - 6 * HOUR, now)).toBe('5m')
  })

  it('returns 15m for ranges <= 24 hours', () => {
    expect(computeAutoInterval(now - 12 * HOUR, now)).toBe('15m')
    expect(computeAutoInterval(now - 24 * HOUR, now)).toBe('15m')
  })

  it('returns 1h for ranges <= 7 days', () => {
    expect(computeAutoInterval(now - 3 * DAY, now)).toBe('1h')
    expect(computeAutoInterval(now - 7 * DAY, now)).toBe('1h')
  })

  it('returns 3h for ranges > 7 days', () => {
    expect(computeAutoInterval(now - 14 * DAY, now)).toBe('3h')
    expect(computeAutoInterval(now - 30 * DAY, now)).toBe('3h')
  })

  it('handles exact boundary values', () => {
    expect(computeAutoInterval(now - 15 * MINUTE, now)).toBe('10s')
    expect(computeAutoInterval(now - 15 * MINUTE - 1, now)).toBe('30s')
  })
})
