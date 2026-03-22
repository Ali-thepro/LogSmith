import { useState, useRef, useCallback, useEffect } from 'react'
import { Check, X, Loader2, HelpCircle, ChevronDown, ChevronRight, Search } from 'lucide-react'
import { Textarea } from '@/components/ui/textarea'
import { Label } from '@/components/ui/label'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from '@/components/ui/popover'
import {
  Collapsible,
  CollapsibleContent,
  CollapsibleTrigger,
} from '@/components/ui/collapsible'
import {
  Sheet,
  SheetContent,
  SheetHeader,
  SheetTitle,
  SheetTrigger,
} from '@/components/ui/sheet'
import { useQueryValidation } from '../hooks/useQueryValidation'

interface QueryEditorProps {
  value: string
  onChange: (value: string) => void
  fields: string[]
  isLoadingFields: boolean
  noProfile: boolean
  noService: boolean
  error?: string
}

function getCurrentWord(value: string, cursorPos: number): string {
  let start = cursorPos
  while (start > 0 && !/[\s(]/.test(value[start - 1])) {
    start--
  }
  return value.substring(start, cursorPos)
}

const OPERATORS = ['AND', 'OR', 'NOT'] as const

export function QueryEditor({
  value,
  onChange,
  fields,
  isLoadingFields,
  noProfile,
  noService,
  error,
}: QueryEditorProps) {
  const textareaRef = useRef<HTMLTextAreaElement>(null)
  const [cursorPosition, setCursorPosition] = useState(0)
  const [suppressSuggestions, setSuppressSuggestions] = useState(false)
  const [selectedIndex, setSelectedIndex] = useState(0)
  const [browserSearch, setBrowserSearch] = useState('')
  const [browserOpen, setBrowserOpen] = useState(false)

  const { valid, error: validationError, isValidating } = useQueryValidation(value)

  const currentWord = getCurrentWord(value, cursorPosition)
  const hasColon = currentWord.includes(':')
  const shouldShowSuggestions = !hasColon && currentWord.length > 0 && fields.length > 0

  const filteredFields = fields.filter(f =>
    f.toLowerCase().startsWith(currentWord.toLowerCase())
  )

  const filteredBrowserFields = fields.filter(f =>
    f.toLowerCase().includes(browserSearch.toLowerCase())
  )

  const showSuggestions =
    shouldShowSuggestions && filteredFields.length > 0 && !suppressSuggestions

  const filterKey = filteredFields.join('|')
  useEffect(() => {
    /* eslint-disable react-hooks/set-state-in-effect -- reset highlight when completion list changes */
    setSelectedIndex(0)
    /* eslint-enable react-hooks/set-state-in-effect */
  }, [filterKey])

  const safeSelectedIndex =
    filteredFields.length === 0
      ? 0
      : Math.min(selectedIndex, filteredFields.length - 1)

  const updateCursor = useCallback(() => {
    if (textareaRef.current) {
      setCursorPosition(textareaRef.current.selectionStart)
    }
  }, [])

  const acceptSuggestion = useCallback((field: string) => {
    const word = getCurrentWord(value, cursorPosition)
    const start = cursorPosition - word.length
    const newValue = value.substring(0, start) + field + ':' + value.substring(cursorPosition)
    onChange(newValue)

    requestAnimationFrame(() => {
      if (textareaRef.current) {
        const newPos = start + field.length + 1
        textareaRef.current.selectionStart = newPos
        textareaRef.current.selectionEnd = newPos
        textareaRef.current.focus()
        setCursorPosition(newPos)
      }
    })
  }, [value, cursorPosition, onChange])

  const insertAtCursor = useCallback((text: string) => {
    const pos = textareaRef.current?.selectionStart ?? value.length
    const before = value.substring(0, pos)
    const after = value.substring(pos)
    const needsLeadingSpace = before.length > 0 && !before.endsWith(' ')
    const insert = (needsLeadingSpace ? ' ' : '') + text
    const newValue = before + insert + after
    onChange(newValue)

    requestAnimationFrame(() => {
      if (textareaRef.current) {
        const newPos = pos + insert.length
        textareaRef.current.selectionStart = newPos
        textareaRef.current.selectionEnd = newPos
        textareaRef.current.focus()
        setCursorPosition(newPos)
      }
    })
  }, [value, onChange])

  const handleKeyDown = (e: React.KeyboardEvent<HTMLTextAreaElement>) => {
    if (!showSuggestions || filteredFields.length === 0) return

    if (e.key === 'ArrowDown') {
      e.preventDefault()
      setSelectedIndex(i => (i + 1) % filteredFields.length)
    } else if (e.key === 'ArrowUp') {
      e.preventDefault()
      setSelectedIndex(i => (i - 1 + filteredFields.length) % filteredFields.length)
    } else if (e.key === 'Tab' || e.key === 'Enter') {
      if (showSuggestions && filteredFields.length > 0) {
        e.preventDefault()
        acceptSuggestion(filteredFields[safeSelectedIndex])
      }
    } else if (e.key === 'Escape') {
      setSuppressSuggestions(true)
    }
  }

  const validationBorderClass = value.trim()
    ? isValidating
      ? 'border-border'
      : valid
        ? 'border-green-500/50'
        : 'border-destructive'
    : 'border-border'

  return (
    <div className="space-y-2">
      <div className="flex items-center justify-between">
        <Label>Query</Label>
        <Sheet>
          <SheetTrigger asChild>
            <Button type="button" variant="ghost" size="icon" className="h-6 w-6">
              <HelpCircle className="h-4 w-4" />
            </Button>
          </SheetTrigger>
          <SheetContent className="overflow-y-auto sm:max-w-lg">
            <SheetHeader>
              <SheetTitle>Query Syntax Reference</SheetTitle>
            </SheetHeader>
            <SyntaxReference />
          </SheetContent>
        </Sheet>
      </div>

      <div className="relative">
        <Popover
          open={showSuggestions}
          onOpenChange={(open) => {
            if (!open) setSuppressSuggestions(true)
          }}
        >
          <PopoverTrigger asChild>
            <div>
              <Textarea
                ref={textareaRef}
                value={value}
                onChange={(e) => {
                  setSuppressSuggestions(false)
                  onChange(e.target.value)
                  updateCursor()
                }}
                onKeyUp={updateCursor}
                onClick={updateCursor}
                onKeyDown={handleKeyDown}
                placeholder="level:ERROR AND service_name:payment-api"
                className={`font-mono text-sm min-h-[80px] pr-8 ${validationBorderClass}`}
              />
              <div className="absolute right-2 top-2">
                {value.trim() && (
                  isValidating ? (
                    <Loader2 className="h-4 w-4 animate-spin text-muted-foreground" />
                  ) : valid ? (
                    <Check className="h-4 w-4 text-green-500" />
                  ) : (
                    <X className="h-4 w-4 text-destructive" />
                  )
                )}
              </div>
            </div>
          </PopoverTrigger>
          {filteredFields.length > 0 && (
            <PopoverContent
              className="w-64 p-0"
              align="start"
              onOpenAutoFocus={(e) => e.preventDefault()}
            >
              <div className="max-h-48 overflow-y-auto">
                {filteredFields.map((field, idx) => (
                  <button
                    key={field}
                    type="button"
                    className={`w-full text-left px-3 py-1.5 text-sm font-mono hover:bg-accent ${
                      idx === safeSelectedIndex ? 'bg-accent' : ''
                    }`}
                    onMouseDown={(e) => {
                      e.preventDefault()
                      acceptSuggestion(field)
                    }}
                  >
                    {field}
                  </button>
                ))}
              </div>
            </PopoverContent>
          )}
        </Popover>

        {!valid && validationError && (
          <p className="text-sm text-destructive mt-1">{validationError}</p>
        )}
        {error && <p className="text-sm text-destructive mt-1">{error}</p>}
      </div>

      {noService && (
        <p className="text-sm text-muted-foreground">
          Select a service to see available fields, or type your query using Lucene syntax
        </p>
      )}
      {!noService && noProfile && (
        <p className="text-sm text-muted-foreground">
          No parser profile configured for this service. Use Lucene syntax manually.
        </p>
      )}
      {isLoadingFields && (
        <div className="flex flex-wrap gap-2">
          {Array.from({ length: 5 }).map((_, i) => (
            <Skeleton key={i} className="h-6 w-20" />
          ))}
        </div>
      )}

      {fields.length > 0 && (
        <Collapsible open={browserOpen} onOpenChange={setBrowserOpen}>
          <CollapsibleTrigger asChild>
            <button
              type="button"
              className="flex items-center gap-1.5 text-sm text-muted-foreground hover:text-foreground transition-colors py-1"
            >
              {browserOpen ? <ChevronDown className="h-3.5 w-3.5" /> : <ChevronRight className="h-3.5 w-3.5" />}
              <span className="font-medium">Field Browser</span>
              <Badge variant="secondary" className="text-[10px] ml-1 h-4 px-1.5">
                {fields.length}
              </Badge>
            </button>
          </CollapsibleTrigger>
          <CollapsibleContent className="space-y-3 pt-2">
            <div className="relative">
              <Search className="absolute left-2.5 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-muted-foreground" />
              <Input
                placeholder="Search fields..."
                value={browserSearch}
                onChange={(e) => setBrowserSearch(e.target.value)}
                className="h-8 pl-8 text-sm"
              />
            </div>
            <div className="flex flex-wrap gap-1.5">
              {filteredBrowserFields.map((field) => (
                <Badge
                  key={field}
                  variant="outline"
                  className="cursor-pointer hover:bg-accent font-mono text-xs transition-colors"
                  onClick={() => insertAtCursor(field + ':')}
                >
                  {field}
                </Badge>
              ))}
              {filteredBrowserFields.length === 0 && (
                <p className="text-sm text-muted-foreground">No fields found</p>
              )}
            </div>
            <div className="flex gap-1.5 pt-1 border-t">
              {OPERATORS.map((op) => (
                <Badge
                  key={op}
                  variant="secondary"
                  className="cursor-pointer hover:bg-accent transition-colors"
                  onClick={() => insertAtCursor(op + ' ')}
                >
                  {op}
                </Badge>
              ))}
            </div>
          </CollapsibleContent>
        </Collapsible>
      )}
    </div>
  )
}

function SyntaxReference() {
  const sections = [
    {
      title: 'Basic Matching',
      examples: [
        { code: 'level:ERROR', desc: 'Field equals value' },
        { code: 'message:"connection timeout"', desc: 'Exact phrase match' },
        { code: 'error', desc: 'Searches default field' },
      ],
    },
    {
      title: 'Boolean Operators',
      examples: [
        { code: 'level:ERROR AND host:prod-*', desc: 'Both must match' },
        { code: 'level:ERROR OR level:WARN', desc: 'Either matches' },
        { code: 'NOT level:DEBUG', desc: 'Exclude matches' },
        { code: '+level:ERROR -method:GET', desc: 'Must / must not have' },
      ],
    },
    {
      title: 'Wildcards',
      examples: [
        { code: 'host:prod-*', desc: 'Zero or more characters' },
        { code: 'level:ERR?R', desc: 'Single character wildcard' },
      ],
    },
    {
      title: 'Range Queries',
      examples: [
        { code: 'status_code:[500 TO 599]', desc: 'Inclusive range' },
        { code: 'response_time:{1000 TO *}', desc: 'Exclusive lower bound' },
        { code: 'response_time:>=1000', desc: 'Shorthand range' },
      ],
    },
    {
      title: 'Phrase & Proximity',
      examples: [
        { code: '"connection refused"', desc: 'Exact phrase' },
        { code: '"error timeout"~5', desc: 'Within 5 positions' },
      ],
    },
    {
      title: 'Field Exists',
      examples: [
        { code: '_exists_:stack_trace', desc: 'Field is present' },
      ],
    },
    {
      title: 'Grouping',
      examples: [
        { code: '(level:ERROR OR level:WARN) AND service:api', desc: '' },
      ],
    },
  ]

  return (
    <div className="space-y-6 mt-6 px-1">
      {sections.map((section) => (
        <div key={section.title}>
          <h3 className="text-sm font-semibold mb-2">{section.title}</h3>
          <div className="space-y-1.5">
            {section.examples.map((ex, i) => (
              <div key={i} className="flex items-baseline gap-3 rounded-md bg-muted/50 px-3 py-2">
                <code className="font-mono text-xs text-primary shrink-0">{ex.code}</code>
                {ex.desc && <span className="text-xs text-muted-foreground">{ex.desc}</span>}
              </div>
            ))}
          </div>
        </div>
      ))}

      <div>
        <h3 className="text-sm font-semibold mb-2">Escaping</h3>
        <div className="rounded-md bg-muted/50 px-3 py-3 space-y-1.5">
          <p className="text-xs text-muted-foreground">
            Special characters: <code className="font-mono">{'+ - = && || > < ! ( ) { } [ ] ^ " ~ * ? : \\ /'}</code>
          </p>
          <p className="text-xs text-muted-foreground">
            Escape with backslash: <code className="font-mono">status\:code</code>
          </p>
        </div>
      </div>

      <div>
        <h3 className="text-sm font-semibold mb-2">Examples</h3>
        <div className="space-y-1.5">
          {[
            'level:ERROR AND service_name:payment-api',
            'status_code:[500 TO 599] AND NOT path:/health',
            'message:"timeout" OR message:"connection refused"',
            'host:prod-* AND response_time:>=5000',
          ].map((ex, i) => (
            <div key={i} className="rounded-md bg-muted/50 px-3 py-2">
              <code className="font-mono text-xs">{ex}</code>
            </div>
          ))}
        </div>
      </div>

      <p className="text-xs text-muted-foreground pb-4">
        Full reference:{' '}
        <a
          href="https://docs.opensearch.org/latest/query-dsl/full-text/query-string/"
          target="_blank"
          rel="noopener noreferrer"
          className="underline hover:text-foreground transition-colors"
        >
          OpenSearch Query String Syntax
        </a>
      </p>
    </div>
  )
}
