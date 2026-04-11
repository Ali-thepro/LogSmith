export interface TimeSeriesDataPoint {
  timestamp: number
  value: number
}

export interface TimeSeriesInput {
  name: string
  data: TimeSeriesDataPoint[]
}

export interface FilledTimeSeries {
  name: string
  data: [number, number][]
}

const UNIT_MS: Record<string, number> = {
  s: 1_000,
  m: 60_000,
  h: 3_600_000,
}

export function parseIntervalToMs(interval: string): number {
  const match = interval.match(/^(\d+)(s|m|h)$/)
  if (!match) throw new Error(`Invalid interval: ${interval}`)
  return Number(match[1]) * UNIT_MS[match[2]]
}

export function generateTimestamps(
  fromMs: number,
  toMs: number,
  intervalMs: number,
): number[] {
  const timestamps: number[] = []
  for (let ts = fromMs; ts <= toMs; ts += intervalMs) {
    timestamps.push(ts)
  }
  return timestamps
}

export function fillTimeSeriesGaps(
  series: TimeSeriesInput[],
  fromMs: number,
  toMs: number,
  intervalMs: number,
): FilledTimeSeries[] {
  // Align grid to interval boundaries so it matches OpenSearch's date_histogram buckets.
  // E.g. if fromMs = 14:03:27 and interval = 5m, start at 14:00:00 (floor to 5m boundary).
  const alignedFrom = Math.floor(fromMs / intervalMs) * intervalMs
  const grid = generateTimestamps(alignedFrom, toMs, intervalMs)

  return series.map((s) => {
    const lookup = new Map<number, number>()
    for (const pt of s.data) {
      // Snap data points to same global interval boundaries
      const snapped = Math.round(pt.timestamp / intervalMs) * intervalMs
      lookup.set(snapped, (lookup.get(snapped) ?? 0) + pt.value)
    }

    return {
      name: s.name,
      data: grid.map((ts): [number, number] => [ts, lookup.get(ts) ?? 0]),
    }
  })
}

const MONTHS = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec']
const pad = (n: number) => String(n).padStart(2, '0')

export function formatAxisTime(value: number | string): string {
  try {
    const d = new Date(value)
    return `${MONTHS[d.getMonth()]} ${d.getDate()} ${pad(d.getHours())}:${pad(d.getMinutes())}`
  } catch {
    return String(value)
  }
}

export function formatSliderLabel(value: number | string): string {
  try {
    const d = new Date(value)
    return `${MONTHS[d.getMonth()]} ${d.getDate()} ${pad(d.getHours())}:${pad(d.getMinutes())}`
  } catch {
    return String(value)
  }
}
