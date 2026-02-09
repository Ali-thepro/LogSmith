import { useState, useEffect, useCallback } from 'react'
import { useForm, FormProvider } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Loader2, UserMinus, RotateCw, XCircle } from 'lucide-react'
import { toast } from 'sonner'
import { cn } from '@/lib/utils'
import { useTenant } from '@/hooks/useTenant'
import { userService } from '@/lib/api/services/user.service'
import { tenantService } from '@/lib/api/services/tenant.service'
import { inviteUserSchema, type InviteUserFormData } from '@/lib/validations/tenant'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { PageHeader } from '@/components/layout/PageHeader'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import type { User, InvitationResponse } from '@/types'

function StatusBadge({ status }: { status: string }) {
  const styles: Record<string, string> = {
    PENDING: 'bg-yellow-100 text-yellow-800 dark:bg-yellow-900/30 dark:text-yellow-400',
    ACCEPTED: 'bg-green-100 text-green-800 dark:bg-green-900/30 dark:text-green-400',
    EXPIRED: 'bg-red-100 text-red-800 dark:bg-red-900/30 dark:text-red-400',
    CANCELLED: 'bg-muted text-muted-foreground',
  }

  return (
    <span className={cn(
      'inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium',
      styles[status] ?? 'bg-muted text-muted-foreground'
    )}>
      {status}
    </span>
  )
}

export function TeamPage() {
  const { currentTenant } = useTenant()
  const [members, setMembers] = useState<User[]>([])
  const [invitations, setInvitations] = useState<InvitationResponse[]>([])
  const [membersLoading, setMembersLoading] = useState(true)
  const [invitationsLoading, setInvitationsLoading] = useState(true)
  const [inviting, setInviting] = useState(false)
  const [removingId, setRemovingId] = useState<string | null>(null)
  const [actionInvId, setActionInvId] = useState<string | null>(null)

  const form = useForm<InviteUserFormData>({
    resolver: zodResolver(inviteUserSchema),
    defaultValues: {
      email: '',
    },
  })

  const loadMembers = useCallback(async () => {
    try {
      const data = await userService.getUsersInTenant()
      setMembers(data)
    } catch {
      toast.error('Failed to load members')
    } finally {
      setMembersLoading(false)
    }
  }, [])

  const loadInvitations = useCallback(async () => {
    if (!currentTenant) return

    try {
      const data = await tenantService.getInvitations(currentTenant.id)
      setInvitations(data)
    } catch {
      toast.error('Failed to load invitations')
    } finally {
      setInvitationsLoading(false)
    }
  }, [currentTenant])

  useEffect(() => {
    if (currentTenant) {
      loadMembers()
      loadInvitations()
    }
  }, [currentTenant, loadMembers, loadInvitations])

  const handleInvite = async (data: InviteUserFormData) => {
    if (!currentTenant) return

    setInviting(true)
    try {
      await tenantService.inviteUser(currentTenant.id, { email: data.email })
      toast.success(`Invitation sent to ${data.email}`)
      form.reset({ email: '' })
      loadInvitations()
    } catch {
      toast.error('Failed to send invitation')
    } finally {
      setInviting(false)
    }
  }

  const handleRemoveMember = async (userId: string) => {
    if (!currentTenant) return

    setRemovingId(userId)
    try {
      await tenantService.removeMember(currentTenant.id, userId)
      setMembers(prev => prev.filter((m) => m.id !== userId))
      toast.success('Member removed')
    } catch {
      toast.error('Failed to remove member')
    } finally {
      setRemovingId(null)
    }
  }

  const handleCancelInvitation = async (invitationId: string) => {
    if (!currentTenant) return

    setActionInvId(invitationId)
    try {
      await tenantService.cancelInvitation(currentTenant.id, invitationId)
      setInvitations(prev => prev.filter((inv) => inv.id !== invitationId))
      toast.success('Invitation cancelled')
    } catch {
      toast.error('Failed to cancel invitation')
    } finally {
      setActionInvId(null)
    }
  }

  const handleResendInvitation = async (invitationId: string) => {
    if (!currentTenant) return

    setActionInvId(invitationId)
    try {
      await tenantService.resendInvitation(currentTenant.id, invitationId)
      toast.success('Invitation resent')
      await loadInvitations()
    } catch {
      toast.error('Failed to resend invitation')
    } finally {
      setActionInvId(null)
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Team Management"
        description="Manage members and invitations"
      />

      {/* Invite Member Card */}
      <Card>
        <CardHeader>
          <CardTitle>Invite Member</CardTitle>
          <CardDescription>Send an invitation to join this organization</CardDescription>
        </CardHeader>
        <CardContent>
          <FormProvider {...form}>
            <form onSubmit={form.handleSubmit(handleInvite)} className="flex gap-3 items-start">
              <div className="flex-1">
                <FormField
                  name="email"
                  label="Email Address"
                  type="email"
                  placeholder="colleague@example.com"
                />
              </div>
              <Button type="submit" disabled={inviting} className="mt-8">
                {inviting && <Loader2 className="mr-2 h-5 w-4 animate-spin" />}
                Send Invite
              </Button>
            </form>
          </FormProvider>
        </CardContent>
      </Card>

      {/* Members Table */}
      <Card>
        <CardHeader>
          <CardTitle>Members</CardTitle>
          <CardDescription>
            {members.length} {members.length === 1 ? 'member' : 'members'} in this organization
          </CardDescription>
        </CardHeader>
        <CardContent>
          {membersLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-12 w-full" />
              <Skeleton className="h-12 w-full" />
            </div>
          ) : members.length === 0 ? (
            <p className="text-sm text-muted-foreground">No members found</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b">
                    <th className="text-left py-3 px-2 font-medium">Name</th>
                    <th className="text-left py-3 px-2 font-medium">Email</th>
                    <th className="text-right py-3 px-2 font-medium">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {members.map((member) => (
                    <tr key={member.id} className="border-b last:border-0 hover:bg-muted/50 transition-colors">
                      <td className="py-3 px-2">{member.displayName}</td>
                      <td className="py-3 px-2 text-muted-foreground">{member.email}</td>
                      <td className="py-3 px-2 text-right">
                        <Tooltip>
                          <TooltipTrigger asChild>
                            <Button
                              variant="ghost"
                              size="sm"
                              disabled={removingId === member.id}
                              onClick={() => handleRemoveMember(member.id)}
                              aria-label={`Remove ${member.displayName}`}
                            >
                              {removingId === member.id ? (
                                <Loader2 className="h-4 w-4 animate-spin" />
                              ) : (
                                <UserMinus className="h-4 w-4" />
                              )}
                            </Button>
                          </TooltipTrigger>
                          <TooltipContent>
                            <p>Remove member</p>
                          </TooltipContent>
                        </Tooltip>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardContent>
      </Card>

      {/* Pending Invitations */}
      <Card>
        <CardHeader>
          <CardTitle>Pending Invitations</CardTitle>
          <CardDescription>Outstanding invitations to this organization</CardDescription>
        </CardHeader>
        <CardContent>
          {invitationsLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-12 w-full" />
            </div>
          ) : invitations.length === 0 ? (
            <p className="text-sm text-muted-foreground">No pending invitations</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b">
                    <th className="text-left py-3 px-2 font-medium">Email</th>
                    <th className="text-left py-3 px-2 font-medium">Sent</th>
                    <th className="text-left py-3 px-2 font-medium">Expires</th>
                    <th className="text-left py-3 px-2 font-medium">Status</th>
                    <th className="text-right py-3 px-2 font-medium">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {invitations.map((inv) => (
                    <tr key={inv.id} className="border-b last:border-0 hover:bg-muted/50 transition-colors">
                      <td className="py-3 px-2">{inv.email}</td>
                      <td className="py-3 px-2 text-muted-foreground">
                        {new Date(inv.sentDate).toLocaleDateString()}
                      </td>
                      <td className="py-3 px-2 text-muted-foreground">
                        {new Date(inv.expiresAt).toLocaleDateString()}
                      </td>
                      <td className="py-3 px-2">
                        <StatusBadge status={inv.status} />
                      </td>
                      <td className="py-3 px-2 text-right">
                        <div className="flex justify-end gap-1">
                          <Tooltip>
                            <TooltipTrigger asChild>
                              <Button
                                variant="ghost"
                                size="sm"
                                disabled={actionInvId === inv.id}
                                onClick={() => handleResendInvitation(inv.id)}
                                aria-label={`Resend invitation to ${inv.email}`}
                              >
                                <RotateCw className="h-4 w-4" />
                              </Button>
                            </TooltipTrigger>
                            <TooltipContent>
                              <p>Resend invitation</p>
                            </TooltipContent>
                          </Tooltip>
                          <Tooltip>
                            <TooltipTrigger asChild>
                              <Button
                                variant="ghost"
                                size="sm"
                                disabled={actionInvId === inv.id}
                                onClick={() => handleCancelInvitation(inv.id)}
                                aria-label={`Cancel invitation to ${inv.email}`}
                              >
                                <XCircle className="h-4 w-4" />
                              </Button>
                            </TooltipTrigger>
                            <TooltipContent>
                              <p>Cancel invitation</p>
                            </TooltipContent>
                          </Tooltip>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
