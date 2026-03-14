import { useState, useMemo } from 'react'
import { Search, Copy, Check } from 'lucide-react'
import { Input } from '@/components/ui/input'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog'
import { GROK_PATTERNS, GROK_PATTERN_CATEGORIES } from '../data/grok-patterns'

interface GrokPatternReferenceProps {
  onInsert: (patternText: string) => void
}

export function GrokPatternReference({ onInsert }: GrokPatternReferenceProps) {
  const [open, setOpen] = useState(false)
  const [search, setSearch] = useState('')
  const [copiedName, setCopiedName] = useState<string | null>(null)
  const [expandedRegex, setExpandedRegex] = useState<Set<string>>(new Set())

  const handleOpenChange = (isOpen: boolean) => {
    setOpen(isOpen)
    if (!isOpen) {
      setTimeout(() => {
        setSearch('')
        setExpandedRegex(new Set())
      }, 200)
    }
  }

  const filtered = useMemo(() => {
    if (!search.trim()) return GROK_PATTERNS
    const q = search.toLowerCase()
    return GROK_PATTERNS.filter(
      (p) => p.name.toLowerCase().includes(q) || p.description.toLowerCase().includes(q) || p.category.toLowerCase().includes(q),
    )
  }, [search])

  const grouped = useMemo(() => {
    const map = new Map<string, typeof filtered>()
    for (const cat of GROK_PATTERN_CATEGORIES) {
      const items = filtered.filter((p) => p.category === cat)
      if (items.length > 0) map.set(cat, items)
    }
    return map
  }, [filtered])

  const handleInsert = (name: string) => {
    onInsert(`%{${name}}`)
    setOpen(false)
  }

  const handleCopy = (name: string) => {
    navigator.clipboard.writeText(`%{${name}}`)
    setCopiedName(name)
    setTimeout(() => setCopiedName(null), 1500)
  }

  const toggleRegex = (name: string) => {
    setExpandedRegex((prev) => {
      const next = new Set(prev)
      if (next.has(name)) next.delete(name)
      else next.add(name)
      return next
    })
  }

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogTrigger asChild>
        <Button type="button" variant="outline" size="sm" className="gap-1.5">
          <Search className="h-3.5 w-3.5" />
          Pattern Reference
        </Button>
      </DialogTrigger>
      <DialogContent className="max-w-2xl max-h-[80vh] flex flex-col"
        aria-describedby={undefined}
        onCloseAutoFocus={(e) => e.preventDefault()}
      >
        <DialogHeader>
          <DialogTitle>Grok Pattern Reference</DialogTitle>
        </DialogHeader>

        <div className="relative">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <Input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search patterns..."
            className="pl-9"
          />
        </div>

        <p className="text-xs text-amber-600 dark:text-amber-400 font-medium">
          Pattern names are CASE-SENSITIVE. Click a pattern to insert it.
        </p>

        <div className="flex-1 min-h-0 overflow-y-auto -mx-6 px-6">
          <div className="space-y-4 pb-4">
            {grouped.size === 0 && (
              <p className="text-sm text-muted-foreground text-center py-8">
                No patterns matching &quot;{search}&quot;
              </p>
            )}
            {Array.from(grouped.entries()).map(([category, patterns]) => (
              <div key={category}>
                <h4 className="text-xs font-semibold text-muted-foreground uppercase tracking-wider mb-2">
                  {category}
                </h4>
                <div className="space-y-1">
                  {patterns.map((p) => (
                    <div
                      key={p.name}
                      className="group rounded-md border px-3 py-2 hover:bg-muted/50 transition-colors"
                    >
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          className="font-mono text-sm text-primary font-medium hover:underline text-left"
                          onClick={() => handleInsert(p.name)}
                          title={`Insert %{${p.name}}`}
                        >
                          %{'{'}
                          {p.name}
                          {'}'}
                        </button>
                        <span className="text-xs text-muted-foreground flex-1 truncate">
                          {p.description}
                        </span>
                        <div className="flex items-center gap-1 opacity-0 group-hover:opacity-100 transition-opacity">
                          <Button
                            type="button"
                            variant="ghost"
                            size="icon"
                            className="h-6 w-6"
                            onClick={() => handleCopy(p.name)}
                            title="Copy pattern"
                          >
                            {copiedName === p.name ? (
                              <Check className="h-3 w-3 text-green-500" />
                            ) : (
                              <Copy className="h-3 w-3" />
                            )}
                          </Button>
                          <Badge
                            variant="secondary"
                            className="text-[10px] cursor-pointer"
                            onClick={() => toggleRegex(p.name)}
                          >
                            regex
                          </Badge>
                        </div>
                      </div>
                      {expandedRegex.has(p.name) && (
                        <pre className="text-[11px] font-mono text-muted-foreground mt-1 bg-muted rounded px-2 py-1 overflow-x-auto">
                          {p.regex}
                        </pre>
                      )}
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>
        </div>
      </DialogContent>
    </Dialog>
  )
}
