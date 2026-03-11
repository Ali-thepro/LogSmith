import { describe, it, expect } from 'vitest'

/**
 * This test replicates the exact sampleLines logic from ParserEditorPage.tsx
 * to verify that multi-line entries preserve newlines when sent to the backend.
 */
function computeSampleLines(
  sampleLogsRaw: string,
  multilineEnabled: boolean,
  multilinePattern: string
): string[] {
  const normalized = sampleLogsRaw
    .replace(/\\n/g, '\n')
    .replace(/\r\n/g, '\n')

  if (!multilineEnabled) {
    return normalized.split('\n').filter((l) => l.trim().length > 0).slice(0, 50)
  }

  try {
    const boundary = new RegExp(multilinePattern)
    const rawLines = normalized.split('\n')
    const entries: string[] = []
    let current = ''

    for (const line of rawLines) {
      if (boundary.test(line)) {
        if (current.trim()) {
          entries.push(current)
        }
        current = line
      } else {
        current = current ? current + '\n' + line : line
      }
    }
    if (current.trim()) {
      entries.push(current)
    }

    return entries.slice(0, 50)
  } catch {
    return normalized.split('\n').filter((l) => l.trim().length > 0).slice(0, 50)
  }
}

describe('multiline joining logic', () => {
  const TIMESTAMP_PRESET = '^\\d{4}[-/]\\d{2}[-/]\\d{2}'

  it('Python traceback: joins continuation lines with actual newlines', () => {
    const raw = [
      '2019-08-01 18:58:05,898 ERROR:Exception on main handler',
      '  Traceback (most recent call last):',
      '    File "python-logger.py", line 9, in make_log',
      '      return word[13]',
      '  IndexError: string index out of range',
    ].join('\n')

    const result = computeSampleLines(raw, true, TIMESTAMP_PRESET)

    expect(result).toHaveLength(1)
    // The single entry MUST contain actual \n characters
    expect(result[0]).toContain('\n')
    expect(result[0]).toContain('Traceback (most recent call last):')
    expect(result[0]).toContain('IndexError: string index out of range')

    // Count newlines: 4 continuation lines = 4 newlines
    const newlineCount = (result[0].match(/\n/g) ?? []).length
    expect(newlineCount).toBe(4)
  })

  it('Java stack trace: joins continuation lines with actual newlines', () => {
    const raw = [
      '2026-03-04T09:07:09.234Z ERROR 43604 --- [core] [nio-8081-exec-4] c.l.core.service.UserService     : Failed to process request',
      '',
      '  java.lang.NullPointerException: Cannot invoke method on null',
      '      at com.logsmith.core.service.UserService.process(UserService.java:42)',
      '      at com.logsmith.core.controller.UserController.handle(UserController.java:25)',
    ].join('\n')

    const result = computeSampleLines(raw, true, TIMESTAMP_PRESET)

    expect(result).toHaveLength(1)
    expect(result[0]).toContain('\n')
    expect(result[0]).toContain('NullPointerException')
    expect(result[0]).toContain('UserService.java:42')
  })

  it('two entries: splits correctly at second timestamp boundary', () => {
    const raw = [
      '2019-08-01 18:58:05,898 ERROR:Exception on main handler',
      '  Traceback (most recent call last):',
      '    File "python-logger.py", line 9, in make_log',
      '2019-08-01 18:58:06,123 INFO:Request processed successfully',
    ].join('\n')

    const result = computeSampleLines(raw, true, TIMESTAMP_PRESET)

    expect(result).toHaveLength(2)
    // First entry: multi-line with traceback
    expect(result[0]).toContain('\n')
    expect(result[0]).toContain('Traceback')
    // Second entry: single line
    expect(result[1]).toBe('2019-08-01 18:58:06,123 INFO:Request processed successfully')
  })

  it('JSON.stringify preserves newlines in sampleLines for API request', () => {
    const raw = [
      '2019-08-01 18:58:05,898 ERROR:Exception on main handler',
      '  Traceback (most recent call last):',
      '  IndexError: string index out of range',
    ].join('\n')

    const sampleLines = computeSampleLines(raw, true, TIMESTAMP_PRESET)

    // This is what axios sends as the request body
    const jsonBody = JSON.stringify({ sampleLines })
    const parsed = JSON.parse(jsonBody)

    // After JSON round-trip, newlines must survive
    expect(parsed.sampleLines[0]).toContain('\n')
    expect(parsed.sampleLines[0]).toContain('Traceback')
    expect(parsed.sampleLines[0]).toContain('IndexError')
  })
})
