import { useState, useEffect } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Bell, Plus, MoreHorizontal } from 'lucide-react'
import { toast } from 'sonner'
import { alertService } from '@/lib/api/services/alert.service'
import { usePermission } from '@/hooks/usePermission'
import { useAuth } from '@/hooks/useAuth'
import { PermissionGate } from '@/components/auth/PermissionGate'
import { PageHeader } from '@/components/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Switch } from '@/components/ui/switch'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import type { AlertRule, Page } from '@/types'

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

export function AlertRulesPage() {
  const [rules, setRules] = useState<Page<AlertRule> | null>(null)
  const [loading, setLoading] = useState(true)
  const [page, setPage] = useState(0)
  const navigate = useNavigate()
  const { isAdmin } = usePermission()
  const { tokenData } = useAuth()
  const currentUserId = tokenData?.sub

  useEffect(() => {
    /* eslint-disable react-hooks/set-state-in-effect*/
    let cancelled = false
    const run = async () => {
      setLoading(true)
      try {
        const data = await alertService.getAlertRules(page, 20)
        if (!cancelled) setRules(data)
      } catch {
        toast.error('Failed to load alert rules')
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void run()
    /* eslint-enable react-hooks/set-state-in-effect */
    return () => {
      cancelled = true
    }
  }, [page])

  const handleToggleStatus = async (rule: AlertRule) => {
    const newStatus = rule.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
    try {
      const updated = await alertService.updateStatus(rule.id, { status: newStatus })
      setRules(prev => prev ? {
        ...prev,
        content: prev.content.map(r => r.id === rule.id ? updated : r),
      } : null)
      toast.success(`Alert ${newStatus.toLowerCase()}`)
    } catch {
      toast.error('Failed to update status')
    }
  }

  const handleDelete = async (rule: AlertRule) => {
    try {
      await alertService.deleteAlertRule(rule.id)
      setRules(prev => prev ? {
        ...prev,
        content: prev.content.filter(r => r.id !== rule.id),
        totalElements: prev.totalElements - 1,
      } : null)
      toast.success('Alert rule deleted')
    } catch {
      toast.error('Failed to delete alert rule')
    }
  }

  const canModify = (rule: AlertRule) =>
    rule.createdBy === currentUserId || isAdmin

  return (
    <div>
      <PageHeader title="Alert Rules" description="Manage alert rules for your services">
        <PermissionGate permission="alert:create">
          <Button onClick={() => navigate('/alerts/new')}>
            <Plus className="h-4 w-4 mr-2" />
            Create Alert Rule
          </Button>
        </PermissionGate>
      </PageHeader>

      {loading ? (
        <div className="space-y-3">
          {Array.from({ length: 5 }).map((_, i) => (
            <Skeleton key={i} className="h-12 w-full" />
          ))}
        </div>
      ) : !rules || rules.empty ? (
        <div className="flex flex-col items-center justify-center py-20 text-muted-foreground">
          <Bell className="h-12 w-12 mb-4" />
          <p className="text-lg mb-4">No alert rules yet</p>
          <PermissionGate permission="alert:create">
            <Button onClick={() => navigate('/alerts/new')}>
              <Plus className="h-4 w-4 mr-2" />
              Create Alert Rule
            </Button>
          </PermissionGate>
        </div>
      ) : (
        <>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead className="w-[120px]">Type</TableHead>
                <TableHead className="w-[80px]">Status</TableHead>
                <TableHead className="w-[150px]">Service</TableHead>
                <TableHead className="w-[150px]">Last Fired</TableHead>
                <TableHead className="w-[180px]">Created By</TableHead>
                <TableHead className="w-[60px]" />
              </TableRow>
            </TableHeader>
            <TableBody>
              {rules.content.map((rule) => (
                <TableRow key={rule.id}>
                  <TableCell>
                    <Link
                      to={`/alerts/${rule.id}`}
                      className="font-medium hover:underline"
                    >
                      {rule.name}
                    </Link>
                  </TableCell>
                  <TableCell>
                    <Badge variant={rule.type === 'THRESHOLD' ? 'outline' : 'secondary'}>
                      {rule.type}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <Switch
                      checked={rule.status === 'ENABLED'}
                      onCheckedChange={() => handleToggleStatus(rule)}
                      disabled={!canModify(rule)}
                    />
                  </TableCell>
                  <TableCell>{rule.serviceName ?? 'All Services'}</TableCell>
                  <TableCell>{formatRelativeTime(rule.lastFiredAt)}</TableCell>
                  <TableCell>{rule.createdByEmail ?? 'Unknown'}</TableCell>
                  <TableCell>
                    <DropdownMenu>
                      <DropdownMenuTrigger asChild>
                        <Button variant="ghost" size="icon" className="h-8 w-8">
                          <MoreHorizontal className="h-4 w-4" />
                        </Button>
                      </DropdownMenuTrigger>
                      <DropdownMenuContent align="end">
                        <DropdownMenuItem onClick={() => navigate(`/alerts/${rule.id}`)}>
                          View
                        </DropdownMenuItem>
                        {canModify(rule) && (
                          <>
                            <DropdownMenuItem onClick={() => navigate(`/alerts/${rule.id}/edit`)}>
                              Edit
                            </DropdownMenuItem>
                            <DropdownMenuItem
                              className="text-destructive"
                              onClick={() => handleDelete(rule)}
                            >
                              Delete
                            </DropdownMenuItem>
                          </>
                        )}
                      </DropdownMenuContent>
                    </DropdownMenu>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>

          <div className="flex items-center justify-between mt-4">
            <p className="text-sm text-muted-foreground">
              Page {rules.number + 1} of {rules.totalPages}
            </p>
            <div className="flex gap-2">
              <Button
                variant="outline"
                size="sm"
                disabled={rules.first}
                onClick={() => setPage(p => p - 1)}
              >
                Previous
              </Button>
              <Button
                variant="outline"
                size="sm"
                disabled={rules.last}
                onClick={() => setPage(p => p + 1)}
              >
                Next
              </Button>
            </div>
          </div>
        </>
      )}
    </div>
  )
}
