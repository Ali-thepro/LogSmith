import { useAuth } from '@/hooks/useAuth'
import { useTenant } from '@/hooks/useTenant'
import { Header } from '@/components/layout/Header'

export function HomePage() {
  const { user, userStatus, token, tokenData, error: authError } = useAuth()
  const { tenants, currentTenant, status: tenantStatus, error: tenantError } = useTenant()

  return (
    <div className="min-h-screen bg-background">
      <Header />

      <main className="container mx-auto px-4 py-8">
        <div className="text-center mb-8">
          <h2 className="text-3xl font-bold mb-4">
            Welcome{user?.firstName ? `, ${user.firstName}` : ''}!
          </h2>
          <p className="text-muted-foreground">
            Your log ingestion dashboard is being built.
          </p>
        </div>

        {/* Debug Panel - Remove in production */}
        <div className="mt-8 p-4 border rounded-lg bg-muted/50 max-w-2xl mx-auto">
          <h3 className="font-semibold mb-4">Debug Info (remove in production)</h3>

          <div className="space-y-3 text-sm">
            <div>
              <strong>Auth Status:</strong>
              <ul className="ml-4 mt-1 space-y-1">
                <li>Token: {token ? `${token.substring(0, 20)}...` : 'None'}</li>
                <li>User Status: {userStatus}</li>
                {authError && <li className="text-destructive">Auth Error: {authError}</li>}
              </ul>
            </div>

            <div>
              <strong>User:</strong>
              {user ? (
                <pre className="ml-4 mt-1 text-xs bg-background p-2 rounded overflow-auto">
                  {JSON.stringify(user, null, 2)}
                </pre>
              ) : (
                <span className="ml-2 text-muted-foreground">Not loaded</span>
              )}
            </div>

            <div>
              <strong>Token Data (decoded JWT):</strong>
              {tokenData ? (
                <pre className="ml-4 mt-1 text-xs bg-background p-2 rounded overflow-auto">
                  {JSON.stringify(tokenData, null, 2)}
                </pre>
              ) : (
                <span className="ml-2 text-muted-foreground">Not available</span>
              )}
            </div>

            <div>
              <strong>Tenant Status:</strong> {tenantStatus}
              {tenantError && <span className="text-destructive ml-2">Error: {tenantError}</span>}
            </div>

            <div>
              <strong>Tenants ({tenants.length}):</strong>
              {tenants.length > 0 ? (
                <pre className="ml-4 mt-1 text-xs bg-background p-2 rounded overflow-auto">
                  {JSON.stringify(tenants, null, 2)}
                </pre>
              ) : (
                <span className="ml-2 text-muted-foreground">None loaded</span>
              )}
            </div>

            <div>
              <strong>Current Tenant:</strong>
              {currentTenant ? (
                <pre className="ml-4 mt-1 text-xs bg-background p-2 rounded overflow-auto">
                  {JSON.stringify(currentTenant, null, 2)}
                </pre>
              ) : (
                <span className="ml-2 text-muted-foreground">None selected</span>
              )}
            </div>
          </div>
        </div>
      </main>
    </div>
  )
}
