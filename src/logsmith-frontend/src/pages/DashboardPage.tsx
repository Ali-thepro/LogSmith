import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Users, Globe, Mail, Activity } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { useTenant } from '@/hooks/useTenant'
import { userService } from '@/lib/api/services/user.service'
import { tenantService } from '@/lib/api/services/tenant.service'
import { serviceService } from '@/lib/api/services/service.service'
import { useDashboardVolume } from '@/hooks/dashboard/useDashboardVolume'
import { useServicesSummary } from '@/hooks/dashboard/useServicesSummary'
import { useRecentAlerts } from '@/hooks/dashboard/useRecentAlerts'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { PageHeader } from '@/components/layout/PageHeader'
import { Skeleton } from '@/components/ui/skeleton'
import { Badge } from '@/components/ui/badge'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { TimeSeriesBarChart } from '@/components/charts/TimeSeriesBarChart'
import type { User, InvitationResponse, Service } from '@/types'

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

const SERVICE_COLORS = [
  '#58a6ff',
  '#bc8cff',
  '#3fb950',
  '#d29922',
  '#f85149',
  '#6b7280',
]

function formatRelativeTime(dateStr: string | null): string {
  if (!dateStr) return 'Never'
  const date = new Date(dateStr)
  const now = new Date()
  const diffMs = now.getTime() - date.getTime()
  const diffMin = Math.floor(diffMs / 60000)
  if (diffMin < 1) return 'Just now'
  if (diffMin < 60) return `${diffMin}m ago`
  const diffHrs = Math.floor(diffMin / 60)
  if (diffHrs < 24) return `${diffHrs}h ago`
  const diffDays = Math.floor(diffHrs / 24)
  return `${diffDays}d ago`
}

export function DashboardPage() {
  const { user } = useAuth()
  const { currentTenant } = useTenant()
  const navigate = useNavigate()

  const [members, setMembers] = useState<User[]>([])
  const [invitations, setInvitations] = useState<InvitationResponse[]>([])
  const [services, setServices] = useState<Service[]>([])
  const [membersLoading, setMembersLoading] = useState(true)
  const [invitationsLoading, setInvitationsLoading] = useState(true)

  const { data: volumeData, loading: volumeLoading } = useDashboardVolume('1h')
  const { data: summaryData, loading: summaryLoading } = useServicesSummary()
  const { data: recentAlerts, loading: alertsLoading } = useRecentAlerts(5)

  useEffect(() => {
    let cancelled = false

    async function loadMembers() {
      try {
        const data = await userService.getUsersInTenant()
        if (!cancelled) setMembers(data)
      } catch {
        //
      } finally {
        if (!cancelled) setMembersLoading(false)
      }
    }

    if (currentTenant) loadMembers()
    else setMembersLoading(false)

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
        if (!cancelled) setInvitations(data)
      } catch {
        //
      } finally {
        if (!cancelled) setInvitationsLoading(false)
      }
    }

    if (currentTenant) loadInvitations()
    else setInvitationsLoading(false)

    return () => {
      cancelled = true
    }
  }, [currentTenant])

  useEffect(() => {
    let cancelled = false

    async function loadServices() {
      try {
        const data = await serviceService.getServices()
        if (!cancelled) setServices(data)
      } catch {
        //
      }
    }

    if (currentTenant) loadServices()

    return () => {
      cancelled = true
    }
  }, [currentTenant])

  const serviceNameById = useMemo(() => {
    const map = new Map<string, string>()
    for (const s of services) map.set(s.id, s.name)
    return map
  }, [services])

  const pendingCount = invitations.filter((inv) => inv.status === 'PENDING').length
  const domainCount = currentTenant?.domains.length ?? 0

  // Volume chart - top 5 services + "Other"
  const { chartSeries, chartFrom, chartTo } = useMemo(() => {
    const now = Date.now()
    const from = now - 24 * 60 * 60 * 1000
    if (!volumeData || volumeData.services.length === 0) {
      return { chartSeries: [], chartFrom: from, chartTo: now }
    }

    const totals = volumeData.services.map((s) => ({
      serviceId: s.serviceId,
      total: s.buckets.reduce((acc, b) => acc + b.count, 0),
    }))
    totals.sort((a, b) => b.total - a.total)

    const top = totals.slice(0, 5).map((t) => t.serviceId)
    const others = totals.slice(5).map((t) => t.serviceId)
    const topSet = new Set(top)

    const topSeries = volumeData.services
      .filter((s) => topSet.has(s.serviceId))
      .map((s, idx) => ({
        name: serviceNameById.get(s.serviceId) ?? s.serviceId.slice(0, 8),
        color: SERVICE_COLORS[idx % SERVICE_COLORS.length],
        data: s.buckets.map(
          (b) => [new Date(b.timestamp).getTime(), b.count] as [number, number]
        ),
      }))

    if (others.length > 0) {
      const otherBuckets = new Map<number, number>()
      for (const s of volumeData.services) {
        if (topSet.has(s.serviceId)) continue
        for (const b of s.buckets) {
          const ts = new Date(b.timestamp).getTime()
          otherBuckets.set(ts, (otherBuckets.get(ts) ?? 0) + b.count)
        }
      }
      const otherData: [number, number][] = Array.from(otherBuckets.entries())
        .sort((a, b) => a[0] - b[0])
        .map(([ts, count]) => [ts, count])
      topSeries.push({
        name: 'Other',
        color: SERVICE_COLORS[5],
        data: otherData,
      })
    }

    return { chartSeries: topSeries, chartFrom: from, chartTo: now }
  }, [volumeData, serviceNameById])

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

      {/* Log Volume Chart */}
      <Card>
        <CardHeader>
          <CardTitle className="text-lg">Log Volume (Last 24 Hours)</CardTitle>
        </CardHeader>
        <CardContent>
          <TimeSeriesBarChart
            series={chartSeries}
            fromMs={chartFrom}
            toMs={chartTo}
            height={320}
            loading={volumeLoading}
            emptyMessage="No log volume yet"
            emptySubMessage="Logs ingested in the last 24 hours will appear here"
          />
        </CardContent>
      </Card>

      {/* Services Summary + Recent Alerts */}
      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle className="text-lg">Services (24h)</CardTitle>
          </CardHeader>
          <CardContent>
            {summaryLoading ? (
              <div className="space-y-2">
                {Array.from({ length: 4 }).map((_, i) => (
                  <Skeleton key={i} className="h-10 w-full" />
                ))}
              </div>
            ) : !summaryData || summaryData.services.length === 0 ? (
              <p className="text-sm text-muted-foreground py-6 text-center">
                No services with logs yet
              </p>
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Service</TableHead>
                    <TableHead className="text-right">24h Logs</TableHead>
                    <TableHead className="text-right">Last Log</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {summaryData.services.map((s) => (
                    <TableRow
                      key={s.serviceId}
                      className="cursor-pointer"
                      onClick={() => navigate(`/logs?serviceId=${s.serviceId}`)}
                    >
                      <TableCell className="font-medium">
                        {serviceNameById.get(s.serviceId) ?? s.serviceId.slice(0, 8)}
                      </TableCell>
                      <TableCell className="text-right">
                        {s.totalLogs24h.toLocaleString()}
                      </TableCell>
                      <TableCell className="text-right text-muted-foreground">
                        {formatRelativeTime(s.lastLogTimestamp)}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-lg">Recent Alerts</CardTitle>
          </CardHeader>
          <CardContent>
            {alertsLoading ? (
              <div className="space-y-2">
                {Array.from({ length: 4 }).map((_, i) => (
                  <Skeleton key={i} className="h-10 w-full" />
                ))}
              </div>
            ) : !recentAlerts || recentAlerts.length === 0 ? (
              <p className="text-sm text-muted-foreground py-6 text-center">
                No alerts have fired yet
              </p>
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Alert</TableHead>
                    <TableHead>Service</TableHead>
                    <TableHead>When</TableHead>
                    <TableHead className="text-right">Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {recentAlerts.map((fire) => (
                    <TableRow
                      key={fire.id}
                      className="cursor-pointer"
                      onClick={() => navigate(`/alerts/${fire.alertRuleId}`)}
                    >
                      <TableCell className="font-medium">
                        {fire.alertRuleName}
                      </TableCell>
                      <TableCell className="text-muted-foreground">
                        {fire.serviceName ?? 'All Services'}
                      </TableCell>
                      <TableCell className="text-muted-foreground">
                        {formatRelativeTime(fire.firedAt)}
                      </TableCell>
                      <TableCell className="text-right">
                        <Badge
                          variant={
                            fire.notificationStatus === 'SUCCESS'
                              ? 'default'
                              : fire.notificationStatus === 'FAILED'
                                ? 'destructive'
                                : 'secondary'
                          }
                        >
                          {fire.notificationStatus === 'PARTIAL_FAILURE'
                            ? 'PARTIAL'
                            : fire.notificationStatus}
                        </Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  )
}
