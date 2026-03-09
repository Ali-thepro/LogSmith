import { useState, useEffect, useCallback, useMemo } from 'react'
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
import { RegexParserConfig } from './components/RegexParserConfig'
import { RedactionConfig } from './components/RedactionConfig'
import { TimestampConfig } from './components/TimestampConfig'
import { PreviewPanel } from './components/PreviewPanel'
import type {
  Service,
  ParserProfile,
  LogFormat,
  JsonParsingRules,
  GrokParsingRules,
  RegexParsingRules,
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

const DEFAULT_REGEX_RULES: RegexParsingRules = {
  type: 'REGEX',
  pattern: '',
  flags: [],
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

  // Editor state
  const [profileName, setProfileName] = useState('')
  const [format, setFormat] = useState<LogFormat | null>(null)
  const [sampleLogsRaw, setSampleLogsRaw] = useState('')
  const [jsonRules, setJsonRules] = useState<JsonParsingRules>({ ...DEFAULT_JSON_RULES })
  const [grokRules, setGrokRules] = useState<GrokParsingRules>({ ...DEFAULT_GROK_RULES })
  const [regexRules, setRegexRules] = useState<RegexParsingRules>({ ...DEFAULT_REGEX_RULES })
  const [redactionRules, setRedactionRules] = useState<RedactionRule[]>([])
  const [timestampField, setTimestampField] = useState('')
  const [timestampFormat, setTimestampFormat] = useState('')

  const sampleLines = useMemo(
    () => sampleLogsRaw.split('\n').filter((l) => l.trim().length > 0).slice(0, 50),
    [sampleLogsRaw]
  )

  const currentRules = useMemo(() => {
    if (!format) return null
    switch (format) {
      case 'JSON': return jsonRules
      case 'GROK': return grokRules
      case 'REGEX': return regexRules
    }
  }, [format, jsonRules, grokRules, regexRules])

  const parsingRulesJson = useMemo(
    () => currentRules ? JSON.stringify(currentRules) : '',
    [currentRules]
  )

  const redactionRulesJson = useMemo(
    () => redactionRules.length > 0 ? JSON.stringify({ rules: redactionRules }) : '',
    [redactionRules]
  )

  const { preview, loading: previewLoading, error: previewError } = useParserPreview({
    format,
    parsingRules: parsingRulesJson,
    redactionRules: redactionRulesJson,
    timestampField,
    timestampFormat,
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

        try {
          const rules = JSON.parse(profile.parsingRules)
          switch (profile.format) {
            case 'JSON': setJsonRules(rules); break
            case 'GROK': setGrokRules(rules); break
            case 'REGEX': setRegexRules(rules); break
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

  useEffect(() => {
    loadExisting()
  }, [loadExisting])

  const handleFormatChange = (newFormat: LogFormat) => {
    setFormat(newFormat)
    if (newFormat === 'JSON') setJsonRules({ ...DEFAULT_JSON_RULES })
    else if (newFormat === 'GROK') setGrokRules({ ...DEFAULT_GROK_RULES })
    else if (newFormat === 'REGEX') setRegexRules({ ...DEFAULT_REGEX_RULES })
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
        } else if (result.detectedFormat === 'REGEX') {
          setRegexRules({
            ...DEFAULT_REGEX_RULES,
            pattern: result.suggestedPattern,
          })
        }
      }

      if (result.suggestedTimestampField) setTimestampField(result.suggestedTimestampField)
      if (result.suggestedTimestampFormat) setTimestampFormat(result.suggestedTimestampFormat)

      const confidencePercent = Math.round(result.confidence * 100)
      if (result.confidence < 0.7) {
        toast.info(
          `Detected ${result.detectedFormat}${result.suggestedTemplateName ? ` (${result.suggestedTemplateName})` : ''} — ${confidencePercent}% confidence. Review the configuration.`
        )
      } else {
        toast.success(
          `Detected ${result.detectedFormat}${result.suggestedTemplateName ? ` (${result.suggestedTemplateName})` : ''} — ${confidencePercent}% confidence`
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
    setSaving(true)

    const sampleLogsPayload = JSON.stringify({
      lines: sampleLines,
      multiline: false,
      multilinePattern: null,
    })

    try {
      if (existingProfile) {
        await parserProfileService.updateProfile(existingProfile.id, {
          name: profileName,
          format,
          parsingRules: parsingRulesJson,
          redactionRules: redactionRulesJson || undefined,
          sampleLogs: sampleLogsPayload,
          timestampField: timestampField || undefined,
          timestampFormat: timestampFormat || undefined,
        })
        toast.success('Parser profile updated')
      } else {
        await parserProfileService.createProfile({
          serviceId,
          name: profileName,
          format,
          parsingRules: parsingRulesJson,
          redactionRules: redactionRulesJson || undefined,
          sampleLogs: sampleLogsPayload,
          timestampField: timestampField || undefined,
          timestampFormat: timestampFormat || undefined,
        })
        toast.success('Parser profile created')
      }
      navigate(`/services/${serviceId}`)
    } catch {
      toast.error('Failed to save parser profile')
    } finally {
      setSaving(false)
    }
  }

  const canSave = profileName.trim().length > 0 && format !== null && parsingRulesJson.length > 0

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
      <ResizablePanelGroup orientation="horizontal" className="flex-1 rounded-lg border">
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
                  {format === 'REGEX' && (
                    <RegexParserConfig config={regexRules} onChange={setRegexRules} />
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
                onFieldChange={setTimestampField}
                onFormatChange={setTimestampFormat}
                availableFields={availableFields}
              />
            </div>
          </div>
        </ResizablePanel>

        <ResizableHandle withHandle />

        {/* Right: Preview */}
        <ResizablePanel defaultSize={45} minSize={25}>
          <div className="h-full flex flex-col min-w-0">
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
