import { useState, useRef, useCallback, useEffect, useMemo } from 'react'
import { NavLink, useLocation } from 'react-router-dom'
import { ChevronRight, ScrollText } from 'lucide-react'
import {
  Sidebar,
  SidebarContent,
  SidebarGroup,
  SidebarGroupContent,
  SidebarGroupLabel,
  SidebarHeader,
  SidebarMenu,
  SidebarMenuButton,
  SidebarMenuItem,
  SidebarMenuSub,
  SidebarMenuSubButton,
  SidebarMenuSubItem,
  useSidebar,
} from '@/components/ui/sidebar'
import {
  Collapsible,
  CollapsibleContent,
  CollapsibleTrigger,
} from '@radix-ui/react-collapsible'
import { routeRegistry, type RouteEntry } from '@/config/routes'
import { usePermission } from '@/hooks/usePermission'

const COLLAPSIBLE_STATE_KEY = 'logsmith:sidebar-collapsible'

function getPersistedCollapsibleState(): Record<string, boolean> {
  try {
    const stored = localStorage.getItem(COLLAPSIBLE_STATE_KEY)
    return stored ? JSON.parse(stored) : {}
  } catch {
    return {}
  }
}

function persistCollapsibleState(state: Record<string, boolean>) {
  localStorage.setItem(COLLAPSIBLE_STATE_KEY, JSON.stringify(state))
}

export function AppSidebar() {
  const { hasPermission } = usePermission()
  const { state: sidebarState, isMobile } = useSidebar()
  const isCollapsed = sidebarState === 'collapsed' && !isMobile
  const navRef = useRef<HTMLElement>(null)

  const { navigation, settings } = useMemo(() => {
    const nav = routeRegistry
      .filter((r) => r.group === 'Navigation' && !r.children)
      .filter((r) => !r.requiredPermission || hasPermission(r.requiredPermission))

    const settingsGroups = routeRegistry
      .filter((r) => r.group === 'Settings' && r.children)
      .map((group) => ({
        ...group,
        children: group.children?.filter(
          (child) => !child.requiredPermission || hasPermission(child.requiredPermission)
        ),
      }))
      .filter((group) => group.children && group.children.length > 0)

    return { navigation: nav, settings: settingsGroups }
  }, [hasPermission])

  const handleNavKeyDown = useCallback(
    (e: React.KeyboardEvent<HTMLElement>) => {
      const nav = navRef.current
      if (!nav) return

      const focusableItems = Array.from(
        nav.querySelectorAll<HTMLElement>('a, button[data-collapsible-trigger]')
      )
      const currentIndex = focusableItems.indexOf(
        document.activeElement as HTMLElement
      )

      switch (e.key) {
        case 'ArrowDown': {
          e.preventDefault()
          const nextIndex =
            currentIndex + 1 >= focusableItems.length ? 0 : currentIndex + 1
          focusableItems[nextIndex]?.focus()
          break
        }
        case 'ArrowUp': {
          e.preventDefault()
          const prevIndex =
            currentIndex - 1 < 0 ? focusableItems.length - 1 : currentIndex - 1
          focusableItems[prevIndex]?.focus()
          break
        }
        case 'ArrowRight': {
          const trigger = document.activeElement as HTMLElement
          if (trigger?.hasAttribute('data-collapsible-trigger')) {
            const state = trigger.closest('[data-state]')?.getAttribute('data-state')
            if (state === 'closed') {
              e.preventDefault()
              trigger.click()
            }
          }
          break
        }
        case 'ArrowLeft': {
          const trigger = document.activeElement as HTMLElement
          if (trigger?.hasAttribute('data-collapsible-trigger')) {
            const state = trigger.closest('[data-state]')?.getAttribute('data-state')
            if (state === 'open') {
              e.preventDefault()
              trigger.click()
            }
          }
          break
        }
      }
    },
    []
  )

  useEffect(() => {
    const handleFocusNav = () => {
      const nav = navRef.current
      if (!nav) return

      const activeLink = nav.querySelector<HTMLElement>('a[aria-current="page"]')
      if (activeLink) {
        activeLink.focus()
        return
      }

      const activeGroupTrigger = nav.querySelector<HTMLElement>(
        '[data-state="open"] [data-collapsible-trigger]'
      )

      const fallback = nav.querySelector<HTMLElement>('a, button[data-collapsible-trigger]')

      ;(activeGroupTrigger ?? fallback)?.focus()
    }

    window.addEventListener('sidebar-focus-nav', handleFocusNav)
    return () => window.removeEventListener('sidebar-focus-nav', handleFocusNav)
  }, [])

  return (
    <Sidebar collapsible="icon">
      <SidebarHeader>
        <SidebarMenu>
          <SidebarMenuItem>
            <SidebarMenuButton size="lg" asChild tooltip="LogSmith">
              <NavLink to="/">
                <div className="bg-sidebar-primary text-sidebar-primary-foreground flex aspect-square size-8 items-center justify-center rounded-lg">
                  <ScrollText className="size-4" />
                </div>
                <span className="font-bold text-lg">LogSmith</span>
              </NavLink>
            </SidebarMenuButton>
          </SidebarMenuItem>
        </SidebarMenu>
      </SidebarHeader>

      <SidebarContent>
        <nav
          ref={navRef}
          onKeyDown={handleNavKeyDown}
          role="navigation"
          aria-label="Main navigation"
        >
          <SidebarGroup>
            <SidebarGroupLabel>Navigation</SidebarGroupLabel>
            <SidebarGroupContent>
              <SidebarMenu>
                {navigation.map((item) => (
                  <NavMenuItem key={item.path} item={item} />
                ))}
              </SidebarMenu>
            </SidebarGroupContent>
          </SidebarGroup>

          {settings.map((group) => (
            <CollapsibleGroup
              key={group.path}
              group={group}
              isCollapsed={isCollapsed}
            />
          ))}
        </nav>
      </SidebarContent>
    </Sidebar>
  )
}

interface NavMenuItemProps {
  item: RouteEntry
}

function NavMenuItem({ item }: NavMenuItemProps) {
  const location = useLocation()
  const isActive =
    item.path === '/'
      ? location.pathname === '/'
      : location.pathname.startsWith(item.path)
  const Icon = item.icon

  return (
    <SidebarMenuItem>
      <SidebarMenuButton asChild isActive={isActive} tooltip={item.label}>
        <NavLink to={item.path} end={item.path === '/'}>
          <Icon />
          <span>{item.label}</span>
        </NavLink>
      </SidebarMenuButton>
    </SidebarMenuItem>
  )
}

interface CollapsibleGroupProps {
  group: RouteEntry
  isCollapsed?: boolean
}

function CollapsibleGroup({ group, isCollapsed }: CollapsibleGroupProps) {
  const location = useLocation()
  const isGroupActive = location.pathname.startsWith(group.path)
  const Icon = group.icon

  const [open, setOpen] = useState(() => {
    const persisted = getPersistedCollapsibleState()
    return persisted[group.path] ?? isGroupActive
  })

  const handleOpenChange = (isOpen: boolean) => {
    setOpen(isOpen)
    const state = getPersistedCollapsibleState()
    persistCollapsibleState({ ...state, [group.path]: isOpen })
  }

  if (isCollapsed) {
    return (
      <SidebarGroup className="pt-0">
        <SidebarMenu>
          <SidebarMenuItem>
            <SidebarMenuButton asChild isActive={isGroupActive} tooltip={group.label}>
              <NavLink to={group.children?.[0]?.path ?? group.path}>
                <Icon />
              </NavLink>
            </SidebarMenuButton>
          </SidebarMenuItem>
        </SidebarMenu>
      </SidebarGroup>
    )
  }

  return (
    <SidebarGroup className='pt-0'>
      <Collapsible open={open} onOpenChange={handleOpenChange} className="group/collapsible">
        <SidebarGroupLabel asChild>
          <CollapsibleTrigger
            data-collapsible-trigger
            className="flex w-full items-center focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 rounded-md"
          >
            <Icon className="mr-2" />
            <span>{group.label}</span>
            <ChevronRight className="ml-auto transition-transform duration-200 group-data-[state=open]/collapsible:rotate-90" />
          </CollapsibleTrigger>
        </SidebarGroupLabel>
        <CollapsibleContent className="mt-1">
          <SidebarGroupContent>
            <SidebarMenu>
              {group.children?.map((child) => (
                <SubItem key={child.path} item={child} />
              ))}
            </SidebarMenu>
          </SidebarGroupContent>
        </CollapsibleContent>
      </Collapsible>
    </SidebarGroup>
  )
}

function SubItem({ item }: { item: RouteEntry }) {
  const location = useLocation()
  const isActive = location.pathname === item.path
  const Icon = item.icon

  return (
    <SidebarMenuItem>
      <SidebarMenuSub>
        <SidebarMenuSubItem>
          <SidebarMenuSubButton asChild isActive={isActive}>
            <NavLink to={item.path} className="flex items-center gap-2">
              {Icon && <Icon className="w-4 h-4" />}
              <span>{item.label}</span>
            </NavLink>
          </SidebarMenuSubButton>
        </SidebarMenuSubItem>
      </SidebarMenuSub>
    </SidebarMenuItem>
  )
}
