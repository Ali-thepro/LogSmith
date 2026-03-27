import { useCallback, useMemo } from 'react'
import { useNavigate } from 'react-router-dom'
import { Command } from 'cmdk'
import { Building2, ChevronRight } from 'lucide-react'
import { useTheme } from '@/hooks/useTheme'
import { useGlobalShortcut } from '@/hooks/useGlobalShortcut'
import { usePermission } from '@/hooks/usePermission'
import { routeRegistry, flattenRoutes, type FlatRouteEntry } from '@/config/routes'
import { cn } from '@/lib/utils'
import { useCommandPalette } from './CommandPaletteContext'
import { formatShortcut } from '@/lib/platform'

const RECENT_ITEMS_KEY = 'logsmith:recent-items'
const MAX_RECENT_ITEMS = 5
const COMMAND_PALETTE_SHORTCUT = 'k'

function getRecentItems(): string[] {
  try {
    const stored = localStorage.getItem(RECENT_ITEMS_KEY)
    return stored ? JSON.parse(stored) : []
  } catch {
    return []
  }
}

function addRecentItem(path: string) {
  const recent = getRecentItems().filter((p) => p !== path)
  recent.unshift(path)
  localStorage.setItem(RECENT_ITEMS_KEY, JSON.stringify(recent.slice(0, MAX_RECENT_ITEMS)))
}

export function CommandPalette() {
  const { open, setOpen, toggle } = useCommandPalette()
  const navigate = useNavigate()
  const { theme, setTheme, isDark } = useTheme()

  const { hasPermission } = usePermission()

  useGlobalShortcut(COMMAND_PALETTE_SHORTCUT, toggle, { meta: true })

  const flatRoutes = useMemo(() => flattenRoutes(routeRegistry), [])

  const accessibleRoutes = useMemo(
    () => flatRoutes.filter((r) => !r.requiredPermission || hasPermission(r.requiredPermission)),
    [flatRoutes, hasPermission]
  )

  // eslint-disable-next-line react-hooks/exhaustive-deps
  const recentPaths = useMemo(() => getRecentItems(), [open])
  const recentRoutes = useMemo(() => {
    return recentPaths
      .map((path) => accessibleRoutes.find((r) => r.path === path))
      .filter((r): r is FlatRouteEntry => r !== undefined)
  }, [recentPaths, accessibleRoutes])

  const handleSelect = useCallback(
    (path: string) => {
      setOpen(false)
      addRecentItem(path)
      navigate(path)
    },
    [navigate, setOpen]
  )

  const handleToggleTheme = useCallback(() => {
    setOpen(false)
    const nextTheme = isDark ? 'light' : 'dark'
    setTheme(nextTheme)
  }, [isDark, setTheme, setOpen])

  const handleCycleTheme = useCallback(() => {
    setOpen(false)
    const themes = ['light', 'dark', 'system'] as const
    const currentIndex = themes.indexOf(theme)
    const nextIndex = (currentIndex + 1) % themes.length
    setTheme(themes[nextIndex])
  }, [theme, setTheme, setOpen])

  const handleSwitchOrg = useCallback(() => {
    setOpen(false)
    setTimeout(() => {
      window.dispatchEvent(new CustomEvent('open-tenant-switcher'))
    }, 100)
  }, [setOpen])

  const renderRouteLabel = (route: FlatRouteEntry) => {
    if (route.parentLabel) {
      return (
        <span className="flex items-center gap-1">
          <span className="text-muted-foreground">{route.parentLabel}</span>
          <ChevronRight className="size-3 text-muted-foreground" />
          <span>{route.label}</span>
        </span>
      )
    }
    return <span>{route.label}</span>
  }

  return (
    <Command.Dialog
      open={open}
      onOpenChange={setOpen}
      label="Command palette"
      className={cn(
        'fixed inset-0 z-50 flex items-start justify-center pt-[20vh]',
        '**:data-cmdk-overlay:fixed **:data-cmdk-overlay:inset-0 **:data-cmdk-overlay:bg-black/50'
      )}
      loop
    >
      <div
        className="fixed inset-0 bg-black/50"
        onClick={() => setOpen(false)}
        aria-hidden="true"
      />
      <div className="relative z-10 w-full max-w-lg rounded-xl border bg-popover text-popover-foreground shadow-2xl">
        <div data-cmdk-input-wrapper="" className="flex items-center border-b px-3">
          <Command.Input
            placeholder="Type a command or search..."
            className="flex h-11 w-full rounded-md bg-transparent py-3 text-sm outline-none placeholder:text-muted-foreground disabled:cursor-not-allowed disabled:opacity-50"
          />
        </div>
        <Command.List className="max-h-75 overflow-y-auto p-2">
          <Command.Empty className="py-6 text-center text-sm text-muted-foreground">
            No results found.
          </Command.Empty>

          {recentRoutes.length > 0 && (
            <>
              <Command.Group heading="Recent" className="**:[[cmdk-group-heading]]:px-2 **:[[cmdk-group-heading]]:py-1.5 **:[[cmdk-group-heading]]:text-xs **:[[cmdk-group-heading]]:font-medium **:[[cmdk-group-heading]]:text-muted-foreground">
                {recentRoutes.map((route) => {
                  const Icon = route.icon
                  return (
                    <Command.Item
                      key={`recent-${route.path}`}
                      value={['recent', route.label, route.parentLabel, ...(route.keywords ?? [])].filter(Boolean).join(' ')}
                      onSelect={() => handleSelect(route.path)}
                      className="relative flex cursor-pointer select-none items-center gap-2 rounded-sm px-2 py-1.5 text-sm outline-none aria-selected:bg-accent aria-selected:text-accent-foreground"
                    >
                      <Icon className="size-4 text-muted-foreground" />
                      {renderRouteLabel(route)}
                    </Command.Item>
                  )
                })}
              </Command.Group>
              <Command.Separator className="my-1 h-px bg-border" />
            </>
          )}

          <Command.Group heading="Navigation" className="**:[[cmdk-group-heading]]:px-2 **:[[cmdk-group-heading]]:py-1.5 **:[[cmdk-group-heading]]:text-xs **:[[cmdk-group-heading]]:font-medium **:[[cmdk-group-heading]]:text-muted-foreground">
            {accessibleRoutes.map((route) => {
              const Icon = route.icon
              return (
                <Command.Item
                  key={route.path}
                  value={[route.label, route.parentLabel, ...(route.keywords ?? [])].filter(Boolean).join(' ')}
                  onSelect={() => handleSelect(route.path)}
                  className="relative flex cursor-pointer select-none items-center gap-2 rounded-sm px-2 py-1.5 text-sm outline-none aria-selected:bg-accent aria-selected:text-accent-foreground"
                >
                  <Icon className="size-4 text-muted-foreground" />
                  {renderRouteLabel(route)}
                </Command.Item>
              )
            })}
          </Command.Group>

          <Command.Separator className="my-1 h-px bg-border" />

          <Command.Group heading="Actions" className="**:[[cmdk-group-heading]]:px-2 **:[[cmdk-group-heading]]:py-1.5 **:[[cmdk-group-heading]]:text-xs **:[[cmdk-group-heading]]:font-medium **:[[cmdk-group-heading]]:text-muted-foreground">
            <Command.Item
              value="switch organization tenant workspace"
              onSelect={handleSwitchOrg}
              className="relative flex cursor-pointer select-none items-center gap-2 rounded-sm px-2 py-1.5 text-sm outline-none aria-selected:bg-accent aria-selected:text-accent-foreground"
            >
              <Building2 className="size-4 text-muted-foreground" />
              <span>Switch Organization</span>
              <kbd className="ml-auto pointer-events-none inline-flex h-5 select-none items-center gap-1 rounded border bg-muted px-1.5 font-mono text-[10px] font-medium text-muted-foreground">
                {formatShortcut('Q')}
              </kbd>
            </Command.Item>
            <Command.Item
              value="toggle theme light dark"
              onSelect={handleToggleTheme}
              className="relative flex cursor-pointer select-none items-center gap-2 rounded-sm px-2 py-1.5 text-sm outline-none aria-selected:bg-accent aria-selected:text-accent-foreground"
            >
              <span>Toggle Theme</span>
              <kbd className="ml-auto pointer-events-none inline-flex h-5 select-none items-center gap-1 rounded border bg-muted px-1.5 font-mono text-[10px] font-medium text-muted-foreground">
                {formatShortcut('T', { meta: true, alt: true })}
              </kbd>
            </Command.Item>
            <Command.Item
              value="cycle theme system"
              onSelect={handleCycleTheme}
              className="relative flex cursor-pointer select-none items-center gap-2 rounded-sm px-2 py-1.5 text-sm outline-none aria-selected:bg-accent aria-selected:text-accent-foreground"
            >
              <span>Cycle Theme (Light / Dark / System)</span>
            </Command.Item>
          </Command.Group>
        </Command.List>
      </div>
    </Command.Dialog>
  )
}
