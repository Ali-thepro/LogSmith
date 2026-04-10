import { describe, it, expect } from 'vitest'
import { getQueryContext } from '@/components/logs/search-bar/query-context'

describe('getQueryContext', () => {
  it('returns field type when cursor is at start of empty query', () => {
    const result = getQueryContext('', 0)
    expect(result.type).toBe('field')
    expect(result.partial).toBe('')
  })

  it('returns field type when typing a field name', () => {
    const result = getQueryContext('hos', 3)
    expect(result.type).toBe('field')
    expect(result.partial).toBe('hos')
    expect(result.replaceStart).toBe(0)
    expect(result.replaceEnd).toBe(3)
  })

  it('returns value type when typing after field:colon', () => {
    const result = getQueryContext('host:serv', 9)
    expect(result.type).toBe('value')
    expect(result.fieldName).toBe('host')
    expect(result.partial).toBe('serv')
    expect(result.replaceStart).toBe(5)
  })

  it('returns value type with empty partial right after colon', () => {
    const result = getQueryContext('level:', 6)
    expect(result.type).toBe('value')
    expect(result.fieldName).toBe('level')
    expect(result.partial).toBe('')
  })

  it('returns field type after AND keyword', () => {
    const result = getQueryContext('level:ERROR AND ', 16)
    expect(result.type).toBe('field')
    expect(result.partial).toBe('')
  })

  it('returns field type after OR keyword', () => {
    const result = getQueryContext('level:ERROR OR ', 15)
    expect(result.type).toBe('field')
    expect(result.partial).toBe('')
  })

  it('returns field type after NOT keyword', () => {
    const result = getQueryContext('NOT ', 4)
    expect(result.type).toBe('field')
    expect(result.partial).toBe('')
  })

  it('returns field type when cursor is at whitespace', () => {
    const result = getQueryContext('level:ERROR  ', 13)
    expect(result.type).toBe('field')
    expect(result.partial).toBe('')
  })

  it('strips opening quote from value partial', () => {
    const result = getQueryContext('host:"serv', 10)
    expect(result.type).toBe('value')
    expect(result.partial).toBe('serv')
  })

  it('handles cursor in middle of query', () => {
    const result = getQueryContext('level:ERROR AND host:server', 24)
    expect(result.type).toBe('value')
    expect(result.fieldName).toBe('host')
    expect(result.partial).toBe('ser')
  })
})
