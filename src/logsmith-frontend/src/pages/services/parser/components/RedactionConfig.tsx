import { useState } from 'react'
import { Plus, Trash2, ChevronDown, ChevronRight } from 'lucide-react'
import { Label } from '@/components/ui/label'
import { Input } from '@/components/ui/input'
import { Button } from '@/components/ui/button'
import { Switch } from '@/components/ui/switch'
import { Badge } from '@/components/ui/badge'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import type { RedactionRule } from '@/types'

interface RedactionConfigProps {
  rules: RedactionRule[]
  onChange: (rules: RedactionRule[]) => void
  availableFields: string[]
}

const BUILT_IN_TYPES = [
  { type: 'EMAIL' as const, label: 'Email', defaultReplacement: '[REDACTED_EMAIL]' },
  { type: 'IPV4' as const, label: 'IPv4', defaultReplacement: '[REDACTED_IP]' },
  { type: 'IPV6' as const, label: 'IPv6', defaultReplacement: '[REDACTED_IP]' },
  { type: 'CREDIT_CARD' as const, label: 'Credit Card', defaultReplacement: '[REDACTED_CC]' },
  { type: 'SSN' as const, label: 'SSN', defaultReplacement: '[REDACTED_SSN]' },
]

export function RedactionConfig({ rules, onChange, availableFields }: RedactionConfigProps) {
  const [expandedRules, setExpandedRules] = useState<Set<string>>(new Set())

  const toggleExpand = (id: string) => {
    setExpandedRules((prev) => {
      const next = new Set(prev)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  }

  const addBuiltIn = (builtInType: RedactionRule['builtInType']) => {
    if (!builtInType) return
    const existing = rules.find((r) => r.type === 'BUILT_IN' && r.builtInType === builtInType)
    if (existing) return

    const preset = BUILT_IN_TYPES.find((t) => t.type === builtInType)
    const newRule: RedactionRule = {
      id: `built-in-${builtInType!.toLowerCase()}`,
      type: 'BUILT_IN',
      builtInType,
      replacement: preset?.defaultReplacement ?? '[REDACTED]',
      scope: 'GLOBAL',
      scopeFields: [],
      enabled: true,
    }
    onChange([...rules, newRule])
  }

  const addCustom = () => {
    const newRule: RedactionRule = {
      id: `custom-${Date.now()}`,
      type: 'CUSTOM',
      pattern: '',
      replacement: '[REDACTED]',
      scope: 'GLOBAL',
      scopeFields: [],
      enabled: true,
    }
    onChange([...rules, newRule])
    setExpandedRules((prev) => new Set(prev).add(newRule.id))
  }

  const updateRule = (id: string, updates: Partial<RedactionRule>) => {
    onChange(rules.map((r) => (r.id === id ? { ...r, ...updates } : r)))
  }

  const removeRule = (id: string) => {
    onChange(rules.filter((r) => r.id !== id))
  }

  const activeBuiltInTypes = rules
    .filter((r) => r.type === 'BUILT_IN')
    .map((r) => r.builtInType)

  return (
    <div className="space-y-4">
      <div className="space-y-2">
        <Label>Built-in Redaction</Label>
        <div className="flex flex-wrap gap-2">
          {BUILT_IN_TYPES.map((preset) => {
            const isActive = activeBuiltInTypes.includes(preset.type)
            return (
              <Badge
                key={preset.type}
                variant={isActive ? 'default' : 'outline'}
                className={`cursor-pointer transition-colors ${
                  isActive ? '' : 'hover:bg-accent'
                }`}
                onClick={() => {
                  if (isActive) {
                    const rule = rules.find((r) => r.type === 'BUILT_IN' && r.builtInType === preset.type)
                    if (rule) removeRule(rule.id)
                  } else {
                    addBuiltIn(preset.type)
                  }
                }}
              >
                {preset.label}
              </Badge>
            )
          })}
        </div>
      </div>

      {/* Active rules */}
      {rules.length > 0 && (
        <div className="space-y-1">
          {rules.map((rule) => (
            <div key={rule.id} className="rounded-md border">
              <div className="flex items-center gap-2 p-2">
                <button
                  type="button"
                  className="flex items-center gap-1 flex-1 text-sm text-left"
                  onClick={() => toggleExpand(rule.id)}
                >
                  {expandedRules.has(rule.id) ? (
                    <ChevronDown className="h-3 w-3 shrink-0" />
                  ) : (
                    <ChevronRight className="h-3 w-3 shrink-0" />
                  )}
                  <span className="truncate">
                    {rule.type === 'BUILT_IN' ? rule.builtInType : 'Custom'}{' '}
                    <span className="text-xs text-muted-foreground">
                      -&gt; {rule.replacement}
                    </span>
                  </span>
                </button>
                <Switch
                  checked={rule.enabled}
                  onCheckedChange={(enabled) => updateRule(rule.id, { enabled })}
                />
                <Button
                  type="button"
                  variant="ghost"
                  size="icon-xs"
                  onClick={() => removeRule(rule.id)}
                >
                  <Trash2 className="h-3 w-3" />
                </Button>
              </div>

              {expandedRules.has(rule.id) && (
                <div className="border-t p-3 space-y-3">
                  {rule.type === 'CUSTOM' && (
                    <div>
                      <Label className="text-xs">Pattern (regex)</Label>
                      <Input
                        className="h-8 text-xs font-mono"
                        value={rule.pattern ?? ''}
                        onChange={(e) => updateRule(rule.id, { pattern: e.target.value })}
                        placeholder="(?i)api[_-]?key[=:]\s*\S+"
                      />
                    </div>
                  )}
                  <div>
                    <Label className="text-xs">Replacement</Label>
                    <Input
                      className="h-8 text-xs"
                      value={rule.replacement}
                      onChange={(e) => updateRule(rule.id, { replacement: e.target.value })}
                    />
                  </div>
                  <div>
                    <Label className="text-xs">Scope</Label>
                    <Select
                      value={rule.scope}
                      onValueChange={(v) => updateRule(rule.id, {
                        scope: v as 'GLOBAL' | 'FIELD',
                        scopeFields: v === 'GLOBAL' ? [] : rule.scopeFields,
                      })}
                    >
                      <SelectTrigger className="h-8 text-xs">
                        <SelectValue />
                      </SelectTrigger>
                      <SelectContent>
                        <SelectItem value="GLOBAL">Global (all fields)</SelectItem>
                        <SelectItem value="FIELD">Specific fields</SelectItem>
                      </SelectContent>
                    </Select>
                  </div>
                  {rule.scope === 'FIELD' && (
                    <div>
                      <Label className="text-xs">Fields</Label>
                      <div className="flex flex-wrap gap-1 mt-1">
                        {availableFields.map((field) => (
                          <Badge
                            key={field}
                            variant={rule.scopeFields.includes(field) ? 'default' : 'outline'}
                            className="cursor-pointer text-xs"
                            onClick={() => {
                              const fields = rule.scopeFields.includes(field)
                                ? rule.scopeFields.filter((f) => f !== field)
                                : [...rule.scopeFields, field]
                              updateRule(rule.id, { scopeFields: fields })
                            }}
                          >
                            {field}
                          </Badge>
                        ))}
                        {availableFields.length === 0 && (
                          <span className="text-xs text-muted-foreground">
                            Run preview to see available fields
                          </span>
                        )}
                      </div>
                    </div>
                  )}
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      <Button type="button" variant="outline" size="sm" onClick={addCustom}>
        <Plus className="h-3 w-3" />
        Add Custom Rule
      </Button>
    </div>
  )
}
