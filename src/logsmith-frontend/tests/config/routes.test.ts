import { describe, it, expect } from 'vitest'
import { routeRegistry, flattenRoutes, type RouteEntry } from '@/config/routes'

describe('routeRegistry', () => {
  it('exports a non-empty array', () => {
    expect(Array.isArray(routeRegistry)).toBe(true)
    expect(routeRegistry.length).toBeGreaterThan(0)
  })

  it('has Dashboard route at /dashboard path', () => {
    const dashboard = routeRegistry.find((r) => r.path === '/dashboard')
    expect(dashboard).toBeDefined()
    expect(dashboard!.label).toBe('Dashboard')
    expect(dashboard!.group).toBe('Navigation')
  })

  it('has Logs route', () => {
    const logs = routeRegistry.find((r) => r.path === '/logs')
    expect(logs).toBeDefined()
    expect(logs!.label).toBe('Logs')
    expect(logs!.group).toBe('Navigation')
  })

  it('has Selective Retrieval route', () => {
    const retrieval = routeRegistry.find((r) => r.path === '/selective-retrieval')
    expect(retrieval).toBeDefined()
    expect(retrieval!.label).toBe('Selective Retrieval')
    expect(retrieval!.group).toBe('Navigation')
  })

  it('has Settings route with children', () => {
    const settings = routeRegistry.find((r) => r.path === '/settings')
    expect(settings).toBeDefined()
    expect(settings!.group).toBe('Settings')
    expect(settings!.children).toBeDefined()
    expect(settings!.children!.length).toBeGreaterThanOrEqual(3)
  })

  it('has correct settings children paths', () => {
    const settings = routeRegistry.find((r) => r.path === '/settings')
    const childPaths = settings!.children!.map((c) => c.path)

    expect(childPaths).toContain('/settings/general')
    expect(childPaths).toContain('/settings/team')
    expect(childPaths).toContain('/settings/profile')
  })

  it('every route has required fields', () => {
    function validateRoute(route: RouteEntry) {
      expect(route.path).toBeDefined()
      expect(typeof route.path).toBe('string')
      expect(route.label).toBeDefined()
      expect(typeof route.label).toBe('string')
      expect(route.icon).toBeDefined()
      expect(['Navigation', 'Settings']).toContain(route.group)

      if (route.children) {
        route.children.forEach(validateRoute)
      }
    }

    routeRegistry.forEach(validateRoute)
  })

  it('every route path starts with /', () => {
    function checkPaths(route: RouteEntry) {
      expect(route.path.startsWith('/')).toBe(true)
      route.children?.forEach(checkPaths)
    }

    routeRegistry.forEach(checkPaths)
  })
})

describe('flattenRoutes', () => {
  it('flattens nested routes into a flat array', () => {
    const flat = flattenRoutes(routeRegistry)

    expect(Array.isArray(flat)).toBe(true)
    // Should not contain the parent Settings route (only its children)
    expect(flat.find((r) => r.path === '/settings')).toBeUndefined()
  })

  it('includes all leaf routes', () => {
    const flat = flattenRoutes(routeRegistry)
    const paths = flat.map((r) => r.path)

    expect(paths).toContain('/dashboard')
    expect(paths).toContain('/logs')
    expect(paths).toContain('/selective-retrieval')
    expect(paths).toContain('/settings/general')
    expect(paths).toContain('/settings/team')
    expect(paths).toContain('/settings/profile')
  })

  it('returns empty array for empty input', () => {
    expect(flattenRoutes([])).toEqual([])
  })

  it('handles routes without children', () => {
    const routes: RouteEntry[] = [
      { path: '/test', label: 'Test', icon: (() => null) as unknown as RouteEntry['icon'], group: 'Navigation' },
    ]

    const flat = flattenRoutes(routes)
    expect(flat).toHaveLength(1)
    expect(flat[0].path).toBe('/test')
  })
})
