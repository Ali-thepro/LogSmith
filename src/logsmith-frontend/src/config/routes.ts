import {
  LayoutDashboard,
  ScrollText,
  Archive,
  Server,
  Bell,
  Settings,
  Users,
  User,
  Shield,
  type LucideIcon,
} from 'lucide-react'

export interface RouteEntry {
  path: string
  label: string
  icon: LucideIcon
  keywords?: string[]
  shortcut?: string
  group: 'Navigation' | 'Settings'
  requiredPermission?: string
  children?: RouteEntry[]
}

export interface FlatRouteEntry extends RouteEntry {
  parentLabel?: string
  parentPath?: string
}

export const routeRegistry: RouteEntry[] = [
  {
    path: '/dashboard',
    label: 'Dashboard',
    icon: LayoutDashboard,
    group: 'Navigation',
    keywords: ['home', 'overview'],
  },
  {
    path: '/services',
    label: 'Services',
    icon: Server,
    group: 'Navigation',
    keywords: ['log service', 'parser', 'ingestion'],
    requiredPermission: 'service:read',
  },
  {
    path: '/alerts',
    label: 'Alerts',
    icon: Bell,
    group: 'Navigation',
    keywords: ['alert', 'notification', 'threshold', 'silence', 'monitor'],
    requiredPermission: 'alert:read',
  },
  {
    path: '/logs',
    label: 'Logs',
    icon: ScrollText,
    group: 'Navigation',
    keywords: ['entries', 'log'],
    requiredPermission: 'log:read',
  },
  {
    path: '/selective-retrieval',
    label: 'Retrieval',
    icon: Archive,
    group: 'Navigation',
    keywords: ['archive', 'retrieval', 'restore'],
    requiredPermission: 'log:read',
  },
  {
    path: '/settings',
    label: 'Settings',
    icon: Settings,
    group: 'Settings',
    children: [
      {
        path: '/settings/general',
        label: 'General',
        icon: Settings,
        group: 'Settings',
        keywords: ['organization', 'org'],
        requiredPermission: 'tenant:read',
      },
      {
        path: '/settings/team',
        label: 'Team',
        icon: Users,
        group: 'Settings',
        keywords: ['members', 'invite'],
        requiredPermission: 'user:read',
      },
      {
        path: '/settings/roles',
        label: 'Roles',
        icon: Shield,
        group: 'Settings',
        keywords: ['permissions', 'rbac'],
        requiredPermission: 'role:read',
      },
      {
        path: '/settings/profile',
        label: 'Profile',
        icon: User,
        group: 'Settings',
        keywords: ['account', 'user'],
      },
    ],
  },
]

export function flattenRoutes(routes: RouteEntry[], parent?: RouteEntry): FlatRouteEntry[] {
  return routes.flatMap((route) => {
    if (route.children) {
      return flattenRoutes(route.children, route)
    }
    return [{
      ...route,
      parentLabel: parent?.label,
      parentPath: parent?.path,
    }]
  })
}
