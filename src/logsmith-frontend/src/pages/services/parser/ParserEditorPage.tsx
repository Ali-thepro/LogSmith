import { useState, useEffect, useCallback, useMemo, useRef } from 'react'
import { useParams, useNavigate, Link } from 'react-router-dom'
import { Loader2, Save, X } from 'lucide-react'
import { toast } from 'sonner'
import { serviceService, parserProfileService } from '@/lib/api/services/service.service'
import { useParserPreview } from '@/hooks/useParserPreview'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Separator } from '@/components/ui/separator'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Breadcrumb,
  BreadcrumbItem,
  BreadcrumbLink,
  BreadcrumbList,
  BreadcrumbPage,
  BreadcrumbSeparator,
} from '@/components/ui/breadcrumb'
import {
  ResizableHandle,
  ResizablePanel,
  ResizablePanelGroup,
} from '@/components/ui/resizable'
import { SampleLogsInput } from './components/SampleLogsInput'
import { FormatSelector } from './components/FormatSelector'
import { JsonParserConfig } from './components/JsonParserConfig'
import { GrokParserConfig } from './components/GrokParserConfig'
import { RedactionConfig } from './components/RedactionConfig'
import { TimestampConfig } from './components/TimestampConfig'
import { PreviewPanel } from './components/PreviewPanel'
import type {
  Service,
  ParserProfile,
  LogFormat,
  TimestampSource,
  JsonParsingRules,
  GrokParsingRules,
  RedactionRule,
} from '@/types'

const DEFAULT_JSON_RULES: JsonParsingRules = {
  type: 'JSON',
  fields: [],
  flattenDepth: 0,
  dropUnmapped: false,
}

const DEFAULT_GROK_RULES: GrokParsingRules = {
  type: 'GROK',
  pattern: '',
  customPatterns: {},
  templateId: null,
  fieldMappings: [],
}

export function ParserEditorPage() {
  const { serviceId } = useParams<{ serviceId: string }>()
  const navigate = useNavigate()

  const [service, setService] = useState<Service | null>(null)
  const [existingProfile, setExistingProfile] = useState<ParserProfile | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [detecting, setDetecting] = useState(false)

  // Snapshot taken after load or successful save - used for dirty detection
  type Snapshot = {
    profileName: string
    format: LogFormat | null
    parsingRulesJson: string
    redactionRulesJson: string
    timestampField: string
    timestampFormat: string
    timestampSource: TimestampSource
    sampleLogsRaw: string
    multilineEnabled: boolean
    multilinePattern: string
  }
  const savedSnapshot = useRef<Snapshot | null>(null)

  // Editor state
  const [profileName, setProfileName] = useState('')
  const [format, setFormat] = useState<LogFormat | null>(null)
  const [sampleLogsRaw, setSampleLogsRaw] = useState('')
  const [jsonRules, setJsonRules] = useState<JsonParsingRules>({ ...DEFAULT_JSON_RULES })
  const [grokRules, setGrokRules] = useState<GrokParsingRules>({ ...DEFAULT_GROK_RULES })
  const [redactionRules, setRedactionRules] = useState<RedactionRule[]>([])
  const [timestampField, setTimestampField] = useState('')
  const [timestampFormat, setTimestampFormat] = useState('')
  const [timestampSource, setTimestampSource] = useState<TimestampSource>('INGEST_TIME')
  const [multilineEnabled, setMultilineEnabled] = useState(false)
  const [multilinePreset, setMultilinePreset] = useState<'timestamp' | 'syslog' | 'custom'>('timestamp')
  const [multilinePattern, setMultilinePattern] = useState('^\\d{4}[-/]\\d{2}[-/]\\d{2}')

  const sampleLines = useMemo(() => {
    // Normalize \r\n literal sequences into actual newlines
    const normalized = sampleLogsRaw
      .replace(/\r\n/g, '\n')

    if (!multilineEnabled) {
      return normalized.split('\n').filter((l) => l.trim().length > 0).slice(0, 50)
    }

    // Multiline mode: lines matching the pattern start a new log entry,
    // all other lines are continuation and get joined with \n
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
      // Invalid regex, fall back to line-by-line
      return normalized.split('\n').filter((l) => l.trim().length > 0).slice(0, 50)
    }
  }, [sampleLogsRaw, multilineEnabled, multilinePattern])

  const currentRules = useMemo(() => {
    if (!format) return null
    switch (format) {
      case 'JSON': return jsonRules
      case 'GROK': return grokRules
    }
  }, [format, jsonRules, grokRules])

  const parsingRulesJson = useMemo(() => {
    if (!currentRules) return ''
    const rules = { ...currentRules }
    if (rules.type === 'GROK') {
      const grok = rules as GrokParsingRules
      return JSON.stringify({
        ...grok,
        fieldMappings: grok.fieldMappings?.filter((m) => m.sourceField.trim() !== '') ?? [],
        customPatterns: Object.fromEntries(
          Object.entries(grok.customPatterns ?? {}).filter(([k]) => k.trim() !== '')
        ),
      })
    }
    if (rules.type === 'JSON') {
      const json = rules as JsonParsingRules
      return JSON.stringify({
        ...json,
        fields: json.fields?.filter((f) => f.sourcePath.trim() !== '') ?? [],
      })
    }
    return JSON.stringify(rules)
  }, [currentRules])

  const redactionRulesJson = useMemo(() => {
    const active = redactionRules.filter(
      (r) => r.enabled !== false && !(r.type === 'CUSTOM' && (!r.pattern || r.pattern.trim() === ''))
    )
    return active.length > 0 ? JSON.stringify({ rules: active }) : ''
  }, [redactionRules])

  const { preview, loading: previewLoading, error: previewError } = useParserPreview({
    format,
    parsingRules: parsingRulesJson,
    redactionRules: redactionRulesJson,
    timestampField,
    timestampFormat,
    timestampSource,
    sampleLines,
  })

  const availableFields = useMemo(() => {
    if (!preview?.results) return []
    const fields = new Set<string>()
    for (const result of preview.results) {
      if (result.parsed) {
        for (const key of Object.keys(result.parsed)) {
          fields.add(key)
        }
      }
    }
    return Array.from(fields).sort()
  }, [preview])

  const loadExisting = useCallback(async () => {
    if (!serviceId) return
    try {
      const svc = await serviceService.getService(serviceId)
      setService(svc)

      if (svc.parserProfileId) {
        const profile = await parserProfileService.getProfile(svc.parserProfileId)
        setExistingProfile(profile)
        setProfileName(profile.name)
        setFormat(profile.format)
        setTimestampField(profile.timestampField ?? '')
        setTimestampFormat(profile.timestampFormat ?? '')
        setTimestampSource(profile.timestampSource ?? 'INGEST_TIME')

        try {
          const rules = JSON.parse(profile.parsingRules)
          switch (profile.format) {
            case 'JSON': setJsonRules(rules); break
            case 'GROK': setGrokRules(rules); break
          }
        } catch { /* invalid JSON, use defaults */ }

        if (profile.redactionRules) {
          try {
            const redaction = JSON.parse(profile.redactionRules)
            if (redaction.rules) setRedactionRules(redaction.rules)
          } catch { /* invalid JSON */ }
        }

        if (profile.sampleLogs) {
          try {
            const samples = JSON.parse(profile.sampleLogs)
            if (samples.lines) setSampleLogsRaw(samples.lines.join('\n'))
            if (samples.multiline) {
              setMultilineEnabled(true)
              if (samples.multilinePattern) {
                setMultilinePattern(samples.multilinePattern)
                if (samples.multilinePattern === '^\\d{4}[-/]\\d{2}[-/]\\d{2}') {
                  setMultilinePreset('timestamp')
                } else if (samples.multilinePattern === '^[A-Z][a-z]{2}\\s+\\d+\\s+\\d{2}:') {
                  setMultilinePreset('syslog')
                } else {
                  setMultilinePreset('custom')
                }
              }
            }
          } catch { /* invalid JSON */ }
        }
      } else {
        setProfileName(`${svc.name} parser`)
      }
    } catch {
      toast.error('Failed to load service')
    } finally {
      setLoading(false)
    }
  }, [serviceId])

  // Store a snapshot of the saved state so we can detect dirty changes
  const captureSnapshot = useCallback(() => {
    savedSnapshot.current = {
      profileName,
      format,
      parsingRulesJson,
      redactionRulesJson,
      timestampField,
      timestampFormat,
      timestampSource,
      sampleLogsRaw,
      multilineEnabled,
      multilinePattern,
    }
  }, [profileName, format, parsingRulesJson, redactionRulesJson, timestampField, timestampFormat, timestampSource, sampleLogsRaw, multilineEnabled, multilinePattern])

  useEffect(() => {
    loadExisting()
  }, [loadExisting])

  // Capture snapshot once the initial load is done
  useEffect(() => {
    if (!loading) {
      captureSnapshot()
    }
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [loading])

  const isDirty = (() => {
    const s = savedSnapshot.current
    if (!s) return true
    return (
      profileName !== s.profileName ||
      format !== s.format ||
      parsingRulesJson !== s.parsingRulesJson ||
      redactionRulesJson !== s.redactionRulesJson ||
      timestampField !== s.timestampField ||
      timestampFormat !== s.timestampFormat ||
      timestampSource !== s.timestampSource ||
      sampleLogsRaw !== s.sampleLogsRaw ||
      multilineEnabled !== s.multilineEnabled ||
      multilinePattern !== s.multilinePattern
    )
  })()

  const handleFormatChange = (newFormat: LogFormat) => {
    setFormat(newFormat)
    if (newFormat === 'JSON') {
      setJsonRules({ ...DEFAULT_JSON_RULES })
      setMultilineEnabled(false)
    } else if (newFormat === 'GROK') {
      setGrokRules({ ...DEFAULT_GROK_RULES })
    }
  }

  const handleMultilinePresetChange = (preset: 'timestamp' | 'syslog' | 'custom') => {
    setMultilinePreset(preset)
    if (preset === 'timestamp') {
      setMultilinePattern('^\\d{4}[-/]\\d{2}[-/]\\d{2}')
    } else if (preset === 'syslog') {
      setMultilinePattern('^[A-Z][a-z]{2}\\s+\\d+\\s+\\d{2}:')
    }
  }

  const handleAutoDetect = async () => {
    if (sampleLines.length === 0) return
    setDetecting(true)
    try {
      const result = await parserProfileService.detect({ sampleLines })

      if (result.confidence < 0.3) {
        toast.warning(
          `Low confidence detection (${Math.round(result.confidence * 100)}%). ` +
          'Try pasting more representative log samples or select format manually.'
        )
        return
      }

      setFormat(result.detectedFormat)

      if (result.suggestedPattern) {
        if (result.detectedFormat === 'GROK') {
          // If a template was detected, fetch it to get fieldMappings
          if (result.suggestedTemplateId) {
            try {
              const template = await parserProfileService.getTemplate(result.suggestedTemplateId)
              setGrokRules({
                ...DEFAULT_GROK_RULES,
                pattern: result.suggestedPattern,
                templateId: result.suggestedTemplateId,
                customPatterns: {},
                fieldMappings: Object.keys(template.expectedFields).map((field) => ({
                  sourceField: field,
                  action: 'KEEP' as const,
                  rename: null,
                })),
              })
            } catch {
              // Fall back to pattern-only if template fetch fails
              setGrokRules({
                ...DEFAULT_GROK_RULES,
                pattern: result.suggestedPattern,
                templateId: result.suggestedTemplateId,
              })
            }
          } else {
            setGrokRules({
              ...DEFAULT_GROK_RULES,
              pattern: result.suggestedPattern,
            })
          }
        }
      }

      if (result.suggestedTimestampField) setTimestampField(result.suggestedTimestampField)
      if (result.suggestedTimestampFormat) setTimestampFormat(result.suggestedTimestampFormat)

      const confidencePercent = Math.round(result.confidence * 100)
      if (result.confidence < 0.7) {
        toast.info(
          `Detected ${result.detectedFormat}${result.suggestedTemplateName ? ` (${result.suggestedTemplateName})` : ''} - ${confidencePercent}% confidence. Review the configuration.`
        )
      } else {
        toast.success(
          `Detected ${result.detectedFormat}${result.suggestedTemplateName ? ` (${result.suggestedTemplateName})` : ''} - ${confidencePercent}% confidence`
        )
      }
    } catch {
      toast.error('Auto-detection failed')
    } finally {
      setDetecting(false)
    }
  }

  const handleSave = async () => {
    if (!serviceId || !format || !currentRules) return

    if (!isDirty) {
      toast.info('No changes to save')
      return
    }

    if (timestampSource === 'FIELD' && preview?.results && preview.results.length > 0) {
      const hasTimestampErrors = preview.results.some((r) => r.timestamp && !r.timestampValid)
      if (hasTimestampErrors) {
        toast.error('Cannot save: one or more log lines have an invalid timestamp. Fix the timestamp field or format before saving.')
        return
      }
    }

    setSaving(true)

    const sampleLogsPayload = JSON.stringify({
      lines: sampleLines,
      multiline: multilineEnabled,
      multilinePattern: multilineEnabled ? multilinePattern : null,
    })

    try {
      if (existingProfile) {
        await parserProfileService.updateProfile(existingProfile.id, {
          name: profileName,
          format,
          parsingRules: parsingRulesJson,
          redactionRules: redactionRulesJson || undefined,
          sampleLogs: sampleLogsPayload,
          timestampField: timestampSource === 'FIELD' ? timestampField || undefined : undefined,
          timestampFormat: timestampSource === 'FIELD' ? timestampFormat || undefined : undefined,
          timestampSource,
        })
        toast.success('Parser profile updated')
        captureSnapshot()
      } else {
        await parserProfileService.createProfile({
          serviceId,
          name: profileName,
          format,
          parsingRules: parsingRulesJson,
          redactionRules: redactionRulesJson || undefined,
          sampleLogs: sampleLogsPayload,
          timestampField: timestampSource === 'FIELD' ? timestampField || undefined : undefined,
          timestampFormat: timestampSource === 'FIELD' ? timestampFormat || undefined : undefined,
          timestampSource,
        })
        toast.success('Parser profile created')
        captureSnapshot()
      }
    } catch {
      toast.error('Failed to save parser profile')
    } finally {
      setSaving(false)
    }
  }

  const canSave = isDirty
    && profileName.trim().length > 0
    && format !== null
    && parsingRulesJson.length > 0
    && (timestampSource !== 'FIELD' || (timestampField.trim().length > 0 && timestampFormat.trim().length > 0))

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-64" />
        <Skeleton className="h-[600px]" />
      </div>
    )
  }

  return (
    <div className="flex flex-col h-[calc(100vh-8rem)] overflow-hidden">
      {/* Header */}
      <div className="space-y-4 pb-4">
        <Breadcrumb>
          <BreadcrumbList>
            <BreadcrumbItem>
              <BreadcrumbLink asChild>
                <Link to="/services">Services</Link>
              </BreadcrumbLink>
            </BreadcrumbItem>
            <BreadcrumbSeparator />
            <BreadcrumbItem>
              <BreadcrumbLink asChild>
                <Link to={`/services/${serviceId}`}>{service?.name ?? 'Service'}</Link>
              </BreadcrumbLink>
            </BreadcrumbItem>
            <BreadcrumbSeparator />
            <BreadcrumbItem>
              <BreadcrumbPage>Parser Configuration</BreadcrumbPage>
            </BreadcrumbItem>
          </BreadcrumbList>
        </Breadcrumb>

        <div className="flex items-center justify-between">
          <h2 className="text-2xl font-semibold tracking-tight">
            {existingProfile ? 'Edit Parser' : 'Configure Parser'}
          </h2>
          <div className="flex items-center gap-2">
            <Button
              variant="outline"
              onClick={() => navigate(`/services/${serviceId}`)}
            >
              <X className="h-4 w-4" />
              Cancel
            </Button>
            <Button onClick={handleSave} disabled={saving || !canSave}>
              {saving ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <Save className="h-4 w-4" />
              )}
              Save
            </Button>
          </div>
        </div>
      </div>

      {/* Split panel */}
      <ResizablePanelGroup orientation="horizontal" className="flex-1 rounded-lg border overflow-hidden">
        {/* Left: Configuration */}
        <ResizablePanel defaultSize={55} minSize={35}>
          <div className="h-full overflow-y-auto overflow-x-hidden p-6 space-y-6 min-w-0">
            {/* Profile name */}
            <div className="space-y-2">
              <Label>Profile Name</Label>
              <Input
                value={profileName}
                onChange={(e) => setProfileName(e.target.value)}
                placeholder="Parser profile name"
              />
            </div>

            <Separator />

            {/* Sample logs */}
            <SampleLogsInput
              value={sampleLogsRaw}
              onChange={setSampleLogsRaw}
              onAutoDetect={handleAutoDetect}
              detecting={detecting}
              lineCount={sampleLines.length}
              format={format}
              multilineEnabled={multilineEnabled}
              onMultilineEnabledChange={setMultilineEnabled}
              multilinePreset={multilinePreset}
              onMultilinePresetChange={handleMultilinePresetChange}
              multilinePattern={multilinePattern}
              onMultilinePatternChange={setMultilinePattern}
            />

            <Separator />

            {/* Format selector */}
            <FormatSelector value={format} onChange={handleFormatChange} />

            {/* Conditional parser config */}
            {format && (
              <>
                <Separator />
                <div>
                  <h3 className="text-sm font-medium mb-3">Parser Configuration</h3>
                  {format === 'JSON' && (
                    <JsonParserConfig config={jsonRules} onChange={setJsonRules} />
                  )}
                  {format === 'GROK' && (
                    <GrokParserConfig config={grokRules} onChange={setGrokRules} />
                  )}
                </div>
              </>
            )}

            <Separator />

            {/* Redaction */}
            <div>
              <h3 className="text-sm font-medium mb-3">Redaction Rules</h3>
              <RedactionConfig
                rules={redactionRules}
                onChange={setRedactionRules}
                availableFields={availableFields}
              />
            </div>

            <Separator />

            {/* Timestamp */}
            <div>
              <h3 className="text-sm font-medium mb-3">Timestamp Configuration</h3>
              <TimestampConfig
                timestampField={timestampField}
                timestampFormat={timestampFormat}
                timestampSource={timestampSource}
                onFieldChange={setTimestampField}
                onFormatChange={setTimestampFormat}
                onSourceChange={setTimestampSource}
                availableFields={availableFields}
              />
            </div>
          </div>
        </ResizablePanel>

        <ResizableHandle withHandle />

        {/* Right: Preview */}
        <ResizablePanel defaultSize={45} minSize={25}>
          <div className="h-full flex flex-col min-w-0 overflow-hidden">
            <div className="px-4 py-3 border-b">
              <h3 className="text-sm font-medium">Preview Output</h3>
            </div>
            <div className="flex-1 min-h-0 min-w-0 overflow-hidden">
              <PreviewPanel
                preview={preview}
                loading={previewLoading}
                error={previewError}
                hasRedaction={redactionRules.length > 0}
              />
            </div>
          </div>
        </ResizablePanel>
      </ResizablePanelGroup>
    </div>
  )
}
