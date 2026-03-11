import { useState, useEffect, useCallback, useRef, useMemo } from 'react'
import { toast } from 'sonner'
import { useDebounce } from './useDebounce'
import { parserProfileService } from '@/lib/api/services/service.service'
import type { LogFormat, TimestampSource, PreviewParserProfileResponse } from '@/types'

interface UseParserPreviewConfig {
  format: LogFormat | null
  parsingRules: string
  redactionRules: string
  timestampField: string
  timestampFormat: string
  timestampSource: TimestampSource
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
    () => JSON.stringify([config.format, config.parsingRules, config.redactionRules, config.timestampField, config.timestampFormat, config.timestampSource, config.sampleLines]),
    [config.format, config.parsingRules, config.redactionRules, config.timestampField, config.timestampFormat, config.timestampSource, config.sampleLines],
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

    // Validate pattern is non-empty for GROK before calling API
    if (format === 'GROK') {
      try {
        const parsed = JSON.parse(parsingRules) as { pattern?: string }
        if (!parsed.pattern || parsed.pattern.trim() === '') {
          setPreview(null)
          return
        }
      } catch {
        setPreview(null)
        return
      }
    }

    setLoading(true)
    setError(null)

    try {
      const tsSource = configRef.current.timestampSource
      const result = await parserProfileService.preview({
        format,
        parsingRules,
        redactionRules: configRef.current.redactionRules || undefined,
        timestampField: tsSource === 'FIELD' ? configRef.current.timestampField || undefined : undefined,
        timestampFormat: tsSource === 'FIELD' ? configRef.current.timestampFormat || undefined : undefined,
        timestampSource: tsSource,
        sampleLines,
      })
      setPreview(result)
    } catch (err: unknown) {
      let message = 'Preview failed'
      if (err && typeof err === 'object') {
        const axiosErr = err as { response?: { data?: { message?: string } } }
        if (axiosErr.response?.data?.message) {
          message = axiosErr.response.data.message
        } else if (err instanceof Error) {
          message = err.message
        }
      }
      setError(message)
      toast.error(message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchPreview()
  }, [debouncedKey, fetchPreview])

  return { preview, loading, error, refetch: fetchPreview }
}
