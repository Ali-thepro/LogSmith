import { useState, useEffect, useCallback } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { Pencil, Trash2, Clock, Zap, Timer, Shield, Mail, User, Calendar } from 'lucide-react'
import { toast } from 'sonner'
import { alertService } from '@/lib/api/services/alert.service'
import { usePermission } from '@/hooks/usePermission'
import { useAuth } from '@/hooks/useAuth'
import { PageHeader } from '@/components/layout/PageHeader'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Switch } from '@/components/ui/switch'
import { Separator } from '@/components/ui/separator'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog'
import { AlertHistoryTable } from './components/AlertHistoryTable'
import { AlertFireTimeline } from '@/components/alerts/AlertFireTimeline'
import { useAlertFireStats } from '@/hooks/alerts/useAlertFireStats'
import type { AlertRule } from '@/types'

function formatDuration(seconds: number): string {
  if (seconds >= 3600) {
    const hours = seconds / 3600
    return hours === 1 ? '1 hour' : `${hours} hours`
  }
  const minutes = seconds / 60
  if (minutes === 1) return '1 minute'
  if (Number.isInteger(minutes)) return `${minutes} minutes`
  return `${seconds} seconds`
}

function formatRelativeTime(dateStr?: string): string {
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

export function AlertRuleDetailPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [rule, setRule] = useState<AlertRule | null>(null)
  const [loading, setLoading] = useState(true)
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const { isAdmin } = usePermission()
  const { tokenData } = useAuth()
  const currentUserId = tokenData?.sub
  const { data: fireStats, loading: statsLoading } = useAlertFireStats(id)

  const loadRule = useCallback(async () => {
    if (!id) {
      setLoading(false)
      return
    }

    setLoading(true)
    try {
      const data = await alertService.getAlertRule(id)
      setRule(data)
    } catch {
      toast.error('Alert rule not found')
      navigate('/alerts')
    } finally {
      setLoading(false)
    }
  }, [id, navigate])

  useEffect(() => {
    void loadRule()
  }, [loadRule])

  const canModify = rule
    ? rule.createdBy === currentUserId || isAdmin
    : false

  const handleToggleStatus = async () => {
    if (!rule) return
    const newStatus = rule.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
    try {
      const updated = await alertService.updateStatus(rule.id, { status: newStatus })
      setRule(updated)
      toast.success(`Alert ${newStatus.toLowerCase()}`)
    } catch {
      toast.error('Failed to update status')
    }
  }

  const handleDelete = async () => {
    if (!rule) return
    try {
      await alertService.deleteAlertRule(rule.id)
      toast.success('Alert rule deleted')
      navigate('/alerts')
    } catch {
      toast.error('Failed to delete alert rule')
    }
  }

  if (loading) {
    return (
      <div className="space-y-4">
        <Skeleton className="h-8 w-64" />
        <Skeleton className="h-64 w-full" />
      </div>
    )
  }

  if (!rule) return null

  return (
    <div className="space-y-6">
      <PageHeader title={rule.name}>
        {canModify && (
          <>
            <Button variant="outline" onClick={() => navigate(`/alerts/${rule.id}/edit`)}>
              <Pencil className="h-4 w-4 mr-2" />
              Edit
            </Button>
            <Dialog open={deleteDialogOpen} onOpenChange={setDeleteDialogOpen}>
              <DialogTrigger asChild>
                <Button variant="destructive">
                  <Trash2 className="h-4 w-4 mr-2" />
                  Delete
                </Button>
              </DialogTrigger>
              <DialogContent>
                <DialogHeader>
                  <DialogTitle>Delete Alert Rule</DialogTitle>
                  <DialogDescription>
                    This will permanently delete &ldquo;{rule.name}&rdquo;. This action cannot be undone.
                  </DialogDescription>
                </DialogHeader>
                <DialogFooter>
                  <Button variant="outline" onClick={() => setDeleteDialogOpen(false)}>
                    Cancel
                  </Button>
                  <Button variant="destructive" onClick={handleDelete}>
                    Delete
                  </Button>
                </DialogFooter>
              </DialogContent>
            </Dialog>
          </>
        )}
      </PageHeader>

      <Card>
        <CardHeader className="pb-4">
          <CardTitle className="text-base">Rule Details</CardTitle>
        </CardHeader>
        <CardContent className="space-y-6">
          {rule.description && (
            <div>
              <p className="text-sm text-muted-foreground">{rule.description}</p>
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-6">
            <DetailField
              icon={<Zap className="h-4 w-4" />}
              label="Type"
            >
              <Badge variant={rule.type === 'THRESHOLD' ? 'outline' : 'secondary'}>
                {rule.type}
              </Badge>
            </DetailField>

            <DetailField
              icon={<Shield className="h-4 w-4" />}
              label="Status"
            >
              <div className="flex items-center gap-2.5">
                <Switch
                  checked={rule.status === 'ENABLED'}
                  onCheckedChange={handleToggleStatus}
                  disabled={!canModify}
                />
                <span className={`text-sm font-medium ${rule.status === 'ENABLED' ? 'text-green-600 dark:text-green-400' : 'text-muted-foreground'}`}>
                  {rule.status}
                </span>
              </div>
            </DetailField>

            <DetailField
              icon={<Zap className="h-4 w-4" />}
              label="Service"
            >
              <span className="text-sm font-medium">{rule.serviceName ?? 'All Services'}</span>
            </DetailField>
          </div>

          <Separator />

          <div>
            <span className="text-xs font-medium text-muted-foreground uppercase tracking-wider">Query</span>
            <pre className="mt-2 bg-muted rounded-lg font-mono text-sm p-4 overflow-x-auto whitespace-pre-wrap break-all">
              {rule.query}
            </pre>
          </div>

          {rule.type === 'THRESHOLD' && (
            <>
              <Separator />
              <div>
                <span className="text-xs font-medium text-muted-foreground uppercase tracking-wider">Threshold</span>
                <p className="mt-1 text-2xl font-semibold tabular-nums">
                  {'>'} {rule.threshold} <span className="text-sm font-normal text-muted-foreground">events</span>
                </p>
              </div>
            </>
          )}

          <Separator />

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-6">
            <DetailField
              icon={<Timer className="h-4 w-4" />}
              label="Window"
            >
              <span className="text-sm font-medium">{formatDuration(rule.windowSeconds)}</span>
            </DetailField>

            <DetailField
              icon={<Clock className="h-4 w-4" />}
              label="Cooldown"
            >
              <span className="text-sm font-medium">{formatDuration(rule.cooldownSeconds)}</span>
            </DetailField>

            <DetailField
              icon={<Zap className="h-4 w-4" />}
              label="Last Fired"
            >
              <span className="text-sm font-medium">{formatRelativeTime(rule.lastFiredAt)}</span>
            </DetailField>
          </div>

          <Separator />

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-6">
            <DetailField
              icon={<User className="h-4 w-4" />}
              label="Created By"
            >
              <span className="text-sm font-medium">{rule.createdByEmail ?? 'Unknown'}</span>
            </DetailField>

            <DetailField
              icon={<Calendar className="h-4 w-4" />}
              label="Created At"
            >
              <span className="text-sm font-medium">{new Date(rule.createdAt).toLocaleString()}</span>
            </DetailField>
          </div>

          <Separator />

          <div>
            <div className="flex items-center gap-2 mb-3">
              <Mail className="h-4 w-4 text-muted-foreground" />
              <span className="text-xs font-medium text-muted-foreground uppercase tracking-wider">Email Channels</span>
            </div>
            <div className="flex flex-wrap gap-2">
              {rule.channels.map((ch, i) => (
                <Badge key={i} variant="outline" className="font-mono text-xs px-3 py-1">
                  {ch.target}
                </Badge>
              ))}
            </div>
          </div>
        </CardContent>
      </Card>

      <div className="grid gap-4 md:grid-cols-3">
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-sm font-medium text-muted-foreground">
              Fired (7 days)
            </CardTitle>
          </CardHeader>
          <CardContent>
            {statsLoading ? (
              <Skeleton className="h-8 w-16" />
            ) : (
              <div className="text-2xl font-bold">
                {fireStats?.fireCount7d ?? 0}
              </div>
            )}
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-sm font-medium text-muted-foreground">
              Last Fired
            </CardTitle>
          </CardHeader>
          <CardContent>
            {statsLoading ? (
              <Skeleton className="h-8 w-24" />
            ) : (
              <div className="text-2xl font-bold">
                {formatRelativeTime(fireStats?.lastFiredAt ?? undefined)}
              </div>
            )}
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-sm font-medium text-muted-foreground">
              Notification Success
            </CardTitle>
          </CardHeader>
          <CardContent>
            {statsLoading ? (
              <Skeleton className="h-8 w-16" />
            ) : (
              <div className="text-2xl font-bold">
                {Math.round((fireStats?.successRate ?? 1) * 100)}%
              </div>
            )}
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Fire Timeline (7 days)</CardTitle>
        </CardHeader>
        <CardContent>
          <AlertFireTimeline ruleId={rule.id} days={7} />
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Fire History</CardTitle>
        </CardHeader>
        <CardContent>
          <AlertHistoryTable ruleId={rule.id} />
        </CardContent>
      </Card>
    </div>
  )
}

function DetailField({
  icon,
  label,
  children,
}: {
  icon: React.ReactNode
  label: string
  children: React.ReactNode
}) {
  return (
    <div className="space-y-1.5">
      <div className="flex items-center gap-1.5">
        <span className="text-muted-foreground">{icon}</span>
        <span className="text-xs font-medium text-muted-foreground uppercase tracking-wider">{label}</span>
      </div>
      <div>{children}</div>
    </div>
  )
}
