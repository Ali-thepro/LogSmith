import { useState, useEffect, useId, useRef } from 'react'
import { Loader2, Trash2 } from 'lucide-react'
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
import { parserProfileService } from '@/lib/api/services/service.service'
import type { GrokParsingRules, ParserTemplate, FieldMapping } from '@/types'
import { GrokPatternReference } from './GrokPatternReference'

interface GrokParserConfigProps {
  config: GrokParsingRules
  onChange: (config: GrokParsingRules) => void
}

interface CustomPatternEntry {
  id: string
  name: string
  value: string
}

export function GrokParserConfig({ config, onChange }: GrokParserConfigProps) {
  const [templates, setTemplates] = useState<ParserTemplate[]>([])
  const [loadingTemplates, setLoadingTemplates] = useState(true)
  const stableId = useId()
  const patternTextareaRef = useRef<HTMLTextAreaElement>(null)

  // Maintain custom patterns as stable array for editing
  const [customPatternEntries, setCustomPatternEntries] = useState<CustomPatternEntry[]>(() =>
    Object.entries(config.customPatterns).map(([name, value], i) => ({
      id: `${stableId}-cp-${i}`,
      name,
      value,
    }))
  )

  // Sync entries back to config when they change
  const syncCustomPatterns = (entries: CustomPatternEntry[]) => {
    const patterns: Record<string, string> = {}
    for (const entry of entries) {
      if (entry.name) {
        patterns[entry.name] = entry.value
      }
    }
    onChange({ ...config, customPatterns: patterns })
  }

  // Sync from config when template changes (config.customPatterns changes externally)
  useEffect(() => {
    const configKeys = Object.keys(config.customPatterns).sort().join(',')
    const entryKeys = customPatternEntries.filter(e => e.name).map(e => e.name).sort().join(',')
    if (configKeys !== entryKeys) {
      setCustomPatternEntries(
        Object.entries(config.customPatterns).map(([name, value], i) => ({
          id: `${stableId}-cp-sync-${i}-${Date.now()}`,
          name,
          value,
        }))
      )
    }
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [config.customPatterns])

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
        fieldMappings: Object.keys(template.expectedFields).map((field) => ({
          sourceField: field,
          action: 'KEEP' as const,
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
      fieldMappings: [...config.fieldMappings, { sourceField: '', action: 'KEEP', rename: null }],
    })
  }

  const updateCustomPatternEntry = (id: string, updates: Partial<CustomPatternEntry>) => {
    const updated = customPatternEntries.map((entry) =>
      entry.id === id ? { ...entry, ...updates } : entry
    )
    setCustomPatternEntries(updated)
    syncCustomPatterns(updated)
  }

  const removeCustomPatternEntry = (id: string) => {
    const updated = customPatternEntries.filter((entry) => entry.id !== id)
    setCustomPatternEntries(updated)
    syncCustomPatterns(updated)
  }

  const addCustomPatternEntry = () => {
    const newEntry: CustomPatternEntry = {
      id: `${stableId}-cp-${Date.now()}`,
      name: '',
      value: '',
    }
    setCustomPatternEntries([...customPatternEntries, newEntry])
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
        <Label>Grok Pattern</Label>
        <Textarea
          ref={patternTextareaRef}
          className="font-mono text-sm min-h-[80px] break-all [overflow-wrap:anywhere]"
          placeholder="%{COMBINEDAPACHELOG}"
          value={config.pattern}
          onChange={(e) => onChange({ ...config, pattern: e.target.value })}
        />
        <div className="flex items-center gap-2">
          <GrokPatternReference
            onInsert={(text) => {
              const textarea = patternTextareaRef.current
              if (textarea) {
                const start = textarea.selectionStart
                const end = textarea.selectionEnd
                const before = config.pattern.substring(0, start)
                const after = config.pattern.substring(end)
                onChange({ ...config, pattern: before + text + after })
                requestAnimationFrame(() => {
                  textarea.focus()
                  const cursorPos = start + text.length
                  textarea.setSelectionRange(cursorPos, cursorPos)
                })
              } else {
                onChange({ ...config, pattern: config.pattern + text })
              }
            }}
          />
          <p className="text-xs text-muted-foreground">
            Name fields with: <code className="font-mono">{'%{PATTERN:field_name}'}</code>
          </p>
        </div>
      </div>

      {/* Custom patterns - stable keys for editing */}
      <div className="space-y-2">
        <Label>Custom Patterns</Label>
        {customPatternEntries.map((entry) => (
          <div key={entry.id} className="flex items-center gap-2">
            <Input
              className="h-8 text-xs font-mono flex-1"
              value={entry.name}
              onChange={(e) => updateCustomPatternEntry(entry.id, { name: e.target.value })}
              placeholder="PATTERN_NAME"
            />
            <Input
              className="h-8 text-xs font-mono flex-2"
              value={entry.value}
              onChange={(e) => updateCustomPatternEntry(entry.id, { value: e.target.value })}
              placeholder="regex pattern"
            />
            <Button
              type="button"
              variant="ghost"
              size="icon-xs"
              onClick={() => removeCustomPatternEntry(entry.id)}
            >
              <Trash2 className="h-3 w-3" />
            </Button>
          </div>
        ))}
        <Button
          type="button"
          variant="outline"
          size="sm"
          onClick={addCustomPatternEntry}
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
                  onValueChange={(v) => updateMapping(i, { action: v as 'KEEP' | 'DROP' })}
                >
                  <SelectTrigger className="h-8 text-xs w-24">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="KEEP">Keep</SelectItem>
                    <SelectItem value="DROP">Drop</SelectItem>
                  </SelectContent>
                </Select>
                <Input
                  className="h-8 text-xs flex-1"
                  value={mapping.rename ?? ''}
                  onChange={(e) => updateMapping(i, { rename: e.target.value || null })}
                  placeholder="rename to"
                  disabled={mapping.action !== 'KEEP'}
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
