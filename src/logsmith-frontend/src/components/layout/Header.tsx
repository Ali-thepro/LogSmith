import { LogOut, Search } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { ThemeToggle } from '@/components/ui/theme-toggle'
import { Button } from '@/components/ui/button'
import { TenantSwitcher } from '@/components/tenant/TenantSwitcher'
import { SidebarTrigger } from '@/components/ui/sidebar'
import { Tooltip, TooltipTrigger, TooltipContent } from '@/components/ui/tooltip'
import { Separator } from '@/components/ui/separator'
import { useCommandPalette } from '@/components/command-palette/CommandPaletteContext'
import { formatShortcut, getKbdClasses } from '@/lib/platform'

export function Header() {
  const { user, logOut } = useAuth()
  const { setOpen } = useCommandPalette()

  return (
    <header className="sticky top-0 z-20 flex h-14 items-center border-b bg-background px-4 gap-2 lg:gap-4">
      <Tooltip>
        <TooltipTrigger asChild>
          <SidebarTrigger className="-ml-1" />
        </TooltipTrigger>
        <TooltipContent>
          <p>{formatShortcut('B')} to open sidebar</p>
        </TooltipContent>
      </Tooltip>
      <Separator orientation="vertical" className="mr-2 h-4" />
      <Button
        variant="ghost"
        size="icon"
        className="sm:hidden"
        onClick={() => setOpen(true)}
        aria-label="Search"
      >
        <Search className="h-4 w-4" />
      </Button>
      <Button
        variant="outline"
        className="relative h-9 w-64 justify-start text-sm text-muted-foreground hidden sm:flex"
        onClick={() => setOpen(true)}
      >
        <Search className="mr-2 h-4 w-4" />
        <span>Search...</span>
        <kbd className={getKbdClasses('ml-auto')}>
          {formatShortcut('K')}
        </kbd>
      </Button>
      <div className="ml-auto flex items-center gap-2 lg:gap-4">
        {user && (
          <span className="text-sm text-muted-foreground hidden lg:inline">
            {user.displayName || user.email}
          </span>
        )}

        <TenantSwitcher />

        <ThemeToggle />
        <Button
          variant="ghost"
          size="sm"
          onClick={logOut}
          className="gap-2"
        >
          <LogOut className="h-4 w-4" />
          <span className="hidden md:inline">Sign out</span>
        </Button>
      </div>
    </header>
  )
}
