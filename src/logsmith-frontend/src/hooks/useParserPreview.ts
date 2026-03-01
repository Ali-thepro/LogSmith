import { useState, useEffect, useCallback, useRef, useMemo } from 'react'
import { useDebounce } from './useDebounce'
import { parserProfileService } from '@/lib/api/services/service.service'
import type { LogFormat, PreviewParserProfileResponse } from '@/types'

interface UseParserPreviewConfig {
  format: LogFormat | null
  parsingRules: string
  redactionRules: string
  timestampField: string
  timestampFormat: string
  sampleLines: string[]
}

interface UseParserPreviewResult {
  preview: PreviewParserProfileResponse | null
  loading: boolean
  error: string | null
  refetch: () => void
}

export function useParserPreview(config: UseParserPreviewConfig): UseParserPreviewResult {
  const [preview, setPreview] = useState<PreviewParserProfileResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const configKey = useMemo(
    () => JSON.stringify([config.format, config.parsingRules, config.redactionRules, config.timestampField, config.timestampFormat, config.sampleLines]),
    [config.format, config.parsingRules, config.redactionRules, config.timestampField, config.timestampFormat, config.sampleLines],
  )

  const debouncedKey = useDebounce(configKey, 500)
  const configRef = useRef(config)
  configRef.current = config

  const fetchPreview = useCallback(async () => {
    const { format, parsingRules, sampleLines } = configRef.current

    if (!format || !parsingRules || sampleLines.length === 0) {
      setPreview(null)
      return
    }

    setLoading(true)
    setError(null)

    try {
      const result = await parserProfileService.preview({
        format,
        parsingRules,
        redactionRules: configRef.current.redactionRules || undefined,
        timestampField: configRef.current.timestampField || undefined,
        timestampFormat: configRef.current.timestampFormat || undefined,
        sampleLines,
      })
      setPreview(result)
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Preview failed'
      setError(message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchPreview()
  }, [debouncedKey, fetchPreview])

  return { preview, loading, error, refetch: fetchPreview }
}
