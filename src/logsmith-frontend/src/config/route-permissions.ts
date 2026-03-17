export const routePermissionMap: Record<string, string> = {
  '/services': 'service:read',
  '/services/:serviceId': 'service:read',
  '/services/:serviceId/parser': 'parser:read',
  '/services/:serviceId/parser/history': 'parser:read',
  '/logs': 'log:read',
  '/settings/general': 'tenant:read',
  '/settings/team': 'user:read',
  '/settings/roles': 'role:read',
  '/settings/roles/new': 'role:create',
  '/settings/roles/:roleId/edit': 'role:update',
}
