import type { QueryContext } from '@/types'

export function getQueryContext(query: string, cursorPos: number): QueryContext {
  const beforeCursor = query.slice(0, cursorPos)
  const afterCursor = query.slice(cursorPos)

  const tokenMatch = beforeCursor.match(/(\S+)$/)
  if (!tokenMatch) {
    return { type: 'field', partial: '', replaceStart: cursorPos, replaceEnd: cursorPos }
  }

  const token = tokenMatch[1]
  const tokenStart = cursorPos - token.length

  const upper = token.toUpperCase()
  if (upper === 'AND' || upper === 'OR' || upper === 'NOT') {
    return { type: 'field', partial: '', replaceStart: cursorPos, replaceEnd: cursorPos }
  }

  const colonIndex = token.indexOf(':')
  if (colonIndex >= 0) {
    const fieldName = token.slice(0, colonIndex)
    const valuePart = token.slice(colonIndex + 1).replace(/^"/, '')
    const afterTokenLength = afterCursor.match(/^\S*/)?.[0]?.length ?? 0
    return {
      type: 'value',
      fieldName,
      partial: valuePart,
      replaceStart: tokenStart + colonIndex + 1,
      replaceEnd: cursorPos + afterTokenLength,
    }
  }

  const afterTokenLength = afterCursor.match(/^\S*/)?.[0]?.length ?? 0
  return {
    type: 'field',
    partial: token,
    replaceStart: tokenStart,
    replaceEnd: cursorPos + afterTokenLength,
  }
}
