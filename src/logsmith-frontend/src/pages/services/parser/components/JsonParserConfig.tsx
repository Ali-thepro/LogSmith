import { useState } from 'react'
import { ChevronRight, ChevronDown, Trash2 } from 'lucide-react'
import { Label } from '@/components/ui/label'
import { Input } from '@/components/ui/input'
import { Switch } from '@/components/ui/switch'
import { Button } from '@/components/ui/button'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import type { JsonParsingRules } from '@/types'

interface JsonParserConfigProps {
  config: JsonParsingRules
  onChange: (config: JsonParsingRules) => void
}

export function JsonParserConfig({ config, onChange }: JsonParserConfigProps) {
  const [expandedFields, setExpandedFields] = useState<Set<number>>(new Set())

  const toggleField = (index: number) => {
    setExpandedFields((prev) => {
      const next = new Set(prev)
      if (next.has(index)) next.delete(index)
      else next.add(index)
      return next
    })
  }

  const updateField = (index: number, updates: Partial<JsonParsingRules['fields'][0]>) => {
    const fields = [...config.fields]
    fields[index] = { ...fields[index], ...updates }
    onChange({ ...config, fields })
  }

  const removeField = (index: number) => {
    const fields = config.fields.filter((_, i) => i !== index)
    onChange({ ...config, fields })
  }

  const addField = () => {
    onChange({
      ...config,
      fields: [...config.fields, { sourcePath: '', action: 'keep', rename: null }],
    })
  }

  return (
    <div className="space-y-4">
      <div className="space-y-2">
        <Label>Field Mappings</Label>
        {config.fields.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            No field mappings. Paste sample logs and auto-detect, or add fields manually.
          </p>
        ) : (
          <div className="space-y-1">
            {config.fields.map((field, i) => (
              <div key={i} className="rounded-md border">
                <button
                  type="button"
                  className="flex w-full items-center gap-2 p-2 text-sm hover:bg-muted/50"
                  onClick={() => toggleField(i)}
                >
                  {expandedFields.has(i) ? (
                    <ChevronDown className="h-3 w-3" />
                  ) : (
                    <ChevronRight className="h-3 w-3" />
                  )}
                  <span className="font-mono text-xs flex-1 text-left truncate">
                    {field.sourcePath || '(empty path)'}
                  </span>
                  <span className={`text-xs px-1.5 py-0.5 rounded ${
                    field.action === 'keep' ? 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400' :
                      field.action === 'drop' ? 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-400' :
                        'bg-muted text-muted-foreground'
                  }`}>
                    {field.action}
                  </span>
                </button>
                {expandedFields.has(i) && (
                  <div className="border-t p-3 space-y-3">
                    <div className="grid grid-cols-2 gap-3">
                      <div>
                        <Label className="text-xs">Source Path</Label>
                        <Input
                          className="h-8 text-xs font-mono"
                          value={field.sourcePath}
                          onChange={(e) => updateField(i, { sourcePath: e.target.value })}
                          placeholder="$.field.path"
                        />
                      </div>
                      <div>
                        <Label className="text-xs">Action</Label>
                        <Select
                          value={field.action}
                          onValueChange={(v) => updateField(i, { action: v as 'keep' | 'drop' | 'ignore' })}
                        >
                          <SelectTrigger className="h-8 text-xs">
                            <SelectValue />
                          </SelectTrigger>
                          <SelectContent>
                            <SelectItem value="keep">Keep</SelectItem>
                            <SelectItem value="drop">Drop</SelectItem>
                            <SelectItem value="ignore">Ignore</SelectItem>
                          </SelectContent>
                        </Select>
                      </div>
                    </div>
                    {field.action === 'keep' && (
                      <div>
                        <Label className="text-xs">Rename to</Label>
                        <Input
                          className="h-8 text-xs"
                          value={field.rename ?? ''}
                          onChange={(e) => updateField(i, { rename: e.target.value || null })}
                          placeholder="Leave empty to keep original name"
                        />
                      </div>
                    )}
                    <Button
                      type="button"
                      variant="ghost"
                      size="xs"
                      className="text-destructive"
                      onClick={() => removeField(i)}
                    >
                      <Trash2 className="h-3 w-3" />
                      Remove
                    </Button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
        <Button type="button" variant="outline" size="sm" onClick={addField}>
          Add Field
        </Button>
      </div>

      <div className="grid grid-cols-2 gap-4">
        <div className="space-y-2">
          <Label>Flatten Depth</Label>
          <Input
            type="number"
            min={0}
            max={10}
            value={config.flattenDepth}
            onChange={(e) => onChange({ ...config, flattenDepth: parseInt(e.target.value) || 0 })}
          />
          <p className="text-xs text-muted-foreground">
            How many levels of nesting to flatten (0 = keep structure)
          </p>
        </div>
        <div className="space-y-2">
          <Label>Drop Unmapped</Label>
          <div className="flex items-center gap-2 pt-1">
            <Switch
              checked={config.dropUnmapped}
              onCheckedChange={(checked) => onChange({ ...config, dropUnmapped: checked })}
            />
            <span className="text-sm text-muted-foreground">
              {config.dropUnmapped ? 'Unlisted fields discarded' : 'Unlisted fields pass through'}
            </span>
          </div>
        </div>
      </div>
    </div>
  )
}
