import { Trash2, Info } from 'lucide-react'
import { Label } from '@/components/ui/label'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import type { RegexParsingRules, FieldMapping } from '@/types'

interface RegexParserConfigProps {
  config: RegexParsingRules
  onChange: (config: RegexParsingRules) => void
}

const REGEX_FLAGS = [
  { value: 'CASE_INSENSITIVE', label: 'Case Insensitive' },
  { value: 'MULTILINE', label: 'Multiline' },
  { value: 'DOTALL', label: 'Dot All' },
]

export function RegexParserConfig({ config, onChange }: RegexParserConfigProps) {
  const toggleFlag = (flag: string) => {
    const flags = config.flags.includes(flag)
      ? config.flags.filter((f) => f !== flag)
      : [...config.flags, flag]
    onChange({ ...config, flags })
  }

  const insertNamedGroup = () => {
    const name = 'field_name'
    const template = `(?<${name}>\\S+)`
    onChange({ ...config, pattern: config.pattern + template })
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

  return (
    <div className="space-y-4">
      {/* Regex pattern */}
      <div className="space-y-2">
        <div className="flex items-center gap-2">
          <Label>Regex Pattern</Label>
          <Tooltip>
            <TooltipTrigger asChild>
              <Info className="h-3.5 w-3.5 text-muted-foreground cursor-help" />
            </TooltipTrigger>
            <TooltipContent side="right" className="max-w-xs">
              <p className="text-xs">
                Use named capture groups like <code className="font-mono">{'(?<name>pattern)'}</code> to extract fields.
              </p>
            </TooltipContent>
          </Tooltip>
        </div>
        <Textarea
          className="font-mono text-sm min-h-[80px]"
          placeholder={'^(?<timestamp>\\S+) (?<level>\\w+) (?<message>.+)$'}
          value={config.pattern}
          onChange={(e) => onChange({ ...config, pattern: e.target.value })}
        />
        <Button type="button" variant="outline" size="sm" onClick={insertNamedGroup}>
          Insert Named Group
        </Button>
      </div>

      {/* Flags */}
      <div className="space-y-2">
        <Label>Flags</Label>
        <div className="flex flex-wrap gap-4">
          {REGEX_FLAGS.map((flag) => (
            <label key={flag.value} className="flex items-center gap-2 text-sm cursor-pointer">
              <Checkbox
                checked={config.flags.includes(flag.value)}
                onCheckedChange={() => toggleFlag(flag.value)}
              />
              {flag.label}
            </label>
          ))}
        </div>
      </div>

      {/* Field mappings */}
      <div className="space-y-2">
        <Label>Field Mappings</Label>
        {config.fieldMappings.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            Run preview to auto-populate fields from named capture groups.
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
