const MINUTE = 60_000
const HOUR = 60 * MINUTE
const DAY = 24 * HOUR

export function computeAutoInterval(fromMs: number, toMs: number): string {
  const rangeMs = toMs - fromMs

  if (rangeMs <= 5 * MINUTE) return '5s'
  if (rangeMs <= 15 * MINUTE) return '10s'
  if (rangeMs <= 1 * HOUR) return '1m'
  if (rangeMs <= 6 * HOUR) return '5m'
  if (rangeMs <= 1 * DAY) return '10m'
  if (rangeMs <= 7 * DAY) return '1h'
  return '3h'
}
