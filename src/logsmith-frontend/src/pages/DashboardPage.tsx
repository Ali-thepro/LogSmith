import { useEffect, useState } from 'react'
import { Users, Globe, Mail, Activity } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { useTenant } from '@/hooks/useTenant'
import { userService } from '@/lib/api/services/user.service'
import { tenantService } from '@/lib/api/services/tenant.service'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { PageHeader } from '@/components/layout/PageHeader'
import { Skeleton } from '@/components/ui/skeleton'
import type { User, InvitationResponse } from '@/types'

interface StatCardProps {
  title: string
  value: string | number
  description: string
  icon: React.ComponentType<{ className?: string }>
  loading?: boolean
}

function StatCard({ title, value, description, icon: Icon, loading }: StatCardProps) {
  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between pb-2">
        <CardTitle className="text-sm font-medium text-muted-foreground">
          {title}
        </CardTitle>
        <Icon className="h-4 w-4 text-muted-foreground" />
      </CardHeader>
      <CardContent>
        {loading ? (
          <Skeleton className="h-8 w-16" />
        ) : (
          <div className="text-2xl font-bold">{value}</div>
        )}
        <p className="text-xs text-muted-foreground mt-1">{description}</p>
      </CardContent>
    </Card>
  )
}

export function DashboardPage() {
  const { user } = useAuth()
  const { currentTenant } = useTenant()
  const [members, setMembers] = useState<User[]>([])
  const [invitations, setInvitations] = useState<InvitationResponse[]>([])
  const [membersLoading, setMembersLoading] = useState(true)
  const [invitationsLoading, setInvitationsLoading] = useState(true)

  useEffect(() => {
    let cancelled = false

    async function loadMembers() {
      try {
        const data = await userService.getUsersInTenant()
        if (!cancelled) {
          setMembers(data)
        }
      } catch {
        //
      } finally {
        if (!cancelled) {
          setMembersLoading(false)
        }
      }
    }

    if (currentTenant) {
      loadMembers()
    } else {
      setMembersLoading(false)
    }

    return () => {
      cancelled = true
    }
  }, [currentTenant])

  useEffect(() => {
    let cancelled = false

    async function loadInvitations() {
      if (!currentTenant) return

      try {
        const data = await tenantService.getInvitations(currentTenant.id)
        if (!cancelled) {
          setInvitations(data)
        }
      } catch {
        //
      } finally {
        if (!cancelled) {
          setInvitationsLoading(false)
        }
      }
    }

    if (currentTenant) {
      loadInvitations()
    } else {
      setInvitationsLoading(false)
    }

    return () => {
      cancelled = true
    }
  }, [currentTenant])

  const pendingCount = invitations.filter((inv) => inv.status === 'PENDING').length
  const domainCount = currentTenant?.domains.length ?? 0

  return (
    <div className="space-y-8">
      <PageHeader
        title={`Welcome${user?.firstName ? `, ${user.firstName}` : ''}!`}
        description={currentTenant ? currentTenant.name : 'Your log ingestion dashboard'}
      />

      {/* Stats Row */}
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <StatCard
          title="Members"
          value={members.length}
          description={members.length === 1 ? 'team member' : 'team members'}
          icon={Users}
          loading={membersLoading}
        />
        <StatCard
          title="Pending Invitations"
          value={pendingCount}
          description="awaiting response"
          icon={Mail}
          loading={invitationsLoading}
        />
        <StatCard
          title="Domains"
          value={domainCount}
          description="configured"
          icon={Globe}
          loading={false}
        />
        <StatCard
          title="Status"
          value="Active"
          description="all systems operational"
          icon={Activity}
          loading={false}
        />
      </div>

      {/* Getting Started / Activity Section */}
      <Card>
        <CardHeader>
          <CardTitle className="text-lg">Getting Started</CardTitle>
          <CardDescription>Set up your log ingestion pipeline</CardDescription>
        </CardHeader>
        <CardContent>
          <div className="space-y-3">
            <div className="flex items-center gap-3 text-sm">
              <div className={`h-2 w-2 rounded-full ${currentTenant ? 'bg-green-500' : 'bg-muted'}`} />
              <span className={currentTenant ? 'text-foreground' : 'text-muted-foreground'}>
                Create an organization
              </span>
            </div>
            <div className="flex items-center gap-3 text-sm">
              <div className={`h-2 w-2 rounded-full ${members.length > 1 ? 'bg-green-500' : 'bg-muted'}`} />
              <span className={members.length > 1 ? 'text-foreground' : 'text-muted-foreground'}>
                Invite team members
              </span>
            </div>
            <div className="flex items-center gap-3 text-sm">
              <div className="h-2 w-2 rounded-full bg-muted" />
              <span className="text-muted-foreground">
                Configure log ingestion (coming soon)
              </span>
            </div>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}
