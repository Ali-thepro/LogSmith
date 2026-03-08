import { useState, useEffect } from 'react'
import { Loader2, Info, Trash2 } from 'lucide-react'
import { Label } from '@/components/ui/label'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { Button } from '@/components/ui/button'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import { parserProfileService } from '@/lib/api/services/service.service'
import type { GrokParsingRules, ParserTemplate, FieldMapping } from '@/types'

interface GrokParserConfigProps {
  config: GrokParsingRules
  onChange: (config: GrokParsingRules) => void
}

const COMMON_GROK_PATTERNS = [
  { name: '%{IP}', desc: 'IPv4 or IPv6 address' },
  { name: '%{HTTPDATE}', desc: 'HTTP date format' },
  { name: '%{WORD}', desc: 'Word characters' },
  { name: '%{NUMBER}', desc: 'Integer or float' },
  { name: '%{GREEDYDATA}', desc: 'Match everything' },
  { name: '%{URIPATH}', desc: 'URI path' },
  { name: '%{COMBINEDAPACHELOG}', desc: 'Apache combined log' },
]

export function GrokParserConfig({ config, onChange }: GrokParserConfigProps) {
  const [templates, setTemplates] = useState<ParserTemplate[]>([])
  const [loadingTemplates, setLoadingTemplates] = useState(true)

  useEffect(() => {
    parserProfileService.getTemplates()
      .then(setTemplates)
      .catch(() => { /* templates unavailable */ })
      .finally(() => setLoadingTemplates(false))
  }, [])

  const handleTemplateSelect = async (templateId: string) => {
    if (templateId === '__custom__') {
      onChange({ ...config, templateId: null, pattern: '', customPatterns: {} })
      return
    }
    try {
      const template = await parserProfileService.getTemplate(templateId)
      onChange({
        ...config,
        templateId: template.id,
        pattern: template.pattern,
        customPatterns: template.customPatterns ?? {},
        fieldMappings: Object.keys(template.expectedFields).map((field) => ({
          sourceField: field,
          action: 'keep' as const,
          rename: null,
        })),
      })
    } catch { /* keep existing config */ }
  }

  const updateMapping = (index: number, updates: Partial<FieldMapping>) => {
    const mappings = [...config.fieldMappings]
    mappings[index] = { ...mappings[index], ...updates }
    onChange({ ...config, fieldMappings: mappings })
  }

  const removeMapping = (index: number) => {
    onChange({
      ...config,
      fieldMappings: config.fieldMappings.filter((_, i) => i !== index),
    })
  }

  const addMapping = () => {
    onChange({
      ...config,
      fieldMappings: [...config.fieldMappings, { sourceField: '', action: 'keep', rename: null }],
    })
  }

  const updateCustomPattern = (key: string, value: string, oldKey?: string) => {
    const patterns = { ...config.customPatterns }
    if (oldKey && oldKey !== key) delete patterns[oldKey]
    patterns[key] = value
    onChange({ ...config, customPatterns: patterns })
  }

  const removeCustomPattern = (key: string) => {
    const patterns = { ...config.customPatterns }
    delete patterns[key]
    onChange({ ...config, customPatterns: patterns })
  }

  return (
    <div className="space-y-4">
      {/* Template selector */}
      <div className="space-y-2">
        <Label>Template</Label>
        {loadingTemplates ? (
          <div className="flex items-center gap-2 text-sm text-muted-foreground">
            <Loader2 className="h-4 w-4 animate-spin" />
            Loading templates...
          </div>
        ) : (
          <Select
            value={config.templateId ?? '__custom__'}
            onValueChange={handleTemplateSelect}
          >
            <SelectTrigger>
              <SelectValue placeholder="Select a template or use custom" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="__custom__">Custom Pattern</SelectItem>
              {templates
                .filter((t) => t.parserType === 'GROK')
                .map((t) => (
                  <SelectItem key={t.id} value={t.id}>
                    {t.name} ({t.category})
                  </SelectItem>
                ))}
            </SelectContent>
          </Select>
        )}
      </div>

      {/* Grok pattern */}
      <div className="space-y-2">
        <div className="flex items-center gap-2">
          <Label>Grok Pattern</Label>
          <Tooltip>
            <TooltipTrigger asChild>
              <Info className="h-3.5 w-3.5 text-muted-foreground cursor-help" />
            </TooltipTrigger>
            <TooltipContent side="right" className="max-w-xs">
              <p className="text-xs font-semibold mb-1">Common Patterns:</p>
              <div className="space-y-0.5">
                {COMMON_GROK_PATTERNS.map((p) => (
                  <p key={p.name} className="text-xs">
                    <code className="font-mono">{p.name}</code> — {p.desc}
                  </p>
                ))}
              </div>
            </TooltipContent>
          </Tooltip>
        </div>
        <Textarea
          className="font-mono text-sm min-h-[80px]"
          placeholder="%{COMBINEDAPACHELOG}"
          value={config.pattern}
          onChange={(e) => onChange({ ...config, pattern: e.target.value })}
        />
      </div>

      {/* Custom patterns */}
      <div className="space-y-2">
        <Label>Custom Patterns</Label>
        {Object.entries(config.customPatterns).map(([key, value]) => (
          <div key={key} className="flex items-center gap-2">
            <Input
              className="h-8 text-xs font-mono flex-1"
              value={key}
              onChange={(e) => updateCustomPattern(e.target.value, value, key)}
              placeholder="PATTERN_NAME"
            />
            <Input
              className="h-8 text-xs font-mono flex-2"
              value={value}
              onChange={(e) => updateCustomPattern(key, e.target.value)}
              placeholder="regex pattern"
            />
            <Button
              type="button"
              variant="ghost"
              size="icon-xs"
              onClick={() => removeCustomPattern(key)}
            >
              <Trash2 className="h-3 w-3" />
            </Button>
          </div>
        ))}
        <Button
          type="button"
          variant="outline"
          size="sm"
          onClick={() => updateCustomPattern(`CUSTOM_${Date.now()}`, '')}
        >
          Add Custom Pattern
        </Button>
      </div>

      {/* Field mappings */}
      <div className="space-y-2">
        <Label>Field Mappings</Label>
        {config.fieldMappings.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            Run preview to auto-populate fields from pattern named groups.
          </p>
        ) : (
          <div className="space-y-2">
            {config.fieldMappings.map((mapping, i) => (
              <div key={i} className="flex items-center gap-2">
                <Input
                  className="h-8 text-xs font-mono flex-1"
                  value={mapping.sourceField}
                  onChange={(e) => updateMapping(i, { sourceField: e.target.value })}
                  placeholder="source field"
                />
                <Select
                  value={mapping.action}
                  onValueChange={(v) => updateMapping(i, { action: v as 'keep' | 'drop' | 'ignore' })}
                >
                  <SelectTrigger className="h-8 text-xs w-24">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="keep">Keep</SelectItem>
                    <SelectItem value="drop">Drop</SelectItem>
                    <SelectItem value="ignore">Ignore</SelectItem>
                  </SelectContent>
                </Select>
                <Input
                  className="h-8 text-xs flex-1"
                  value={mapping.rename ?? ''}
                  onChange={(e) => updateMapping(i, { rename: e.target.value || null })}
                  placeholder="rename to"
                  disabled={mapping.action !== 'keep'}
                />
                <Button
                  type="button"
                  variant="ghost"
                  size="icon-xs"
                  onClick={() => removeMapping(i)}
                >
                  <Trash2 className="h-3 w-3" />
                </Button>
              </div>
            ))}
          </div>
        )}
        <Button type="button" variant="outline" size="sm" onClick={addMapping}>
          Add Field Mapping
        </Button>
      </div>
    </div>
  )
}
