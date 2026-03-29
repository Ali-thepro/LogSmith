import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { useForm, FormProvider } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Loader2, Trash2, X, Plus } from 'lucide-react'
import { toast } from 'sonner'
import { useTenant } from '@/hooks/useTenant'
import { useAppDispatch } from '@/store'
import { setCurrentTenant } from '@/store/slices/tenantSlice'
import { tenantService } from '@/lib/api/services/tenant.service'
import { updateTenantSchema, type UpdateTenantFormData } from '@/lib/validations/tenant'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { PageHeader } from '@/components/layout/PageHeader'
import { PermissionGate } from '@/components/auth/PermissionGate'
import { usePermission } from '@/hooks/usePermission'
import type { Tenant } from '@/types'

export function GeneralSettingsPage() {
  const dispatch = useAppDispatch()
  const navigate = useNavigate()
  const { currentTenant } = useTenant()
  const { hasPermission } = usePermission()
  const [tenant, setTenant] = useState<Tenant | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [deleting, setDeleting] = useState(false)
  const [confirmName, setConfirmName] = useState('')
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false)
  const [domains, setDomains] = useState<string[]>([])
  const [newDomain, setNewDomain] = useState('')

  const form = useForm<UpdateTenantFormData>({
    resolver: zodResolver(updateTenantSchema),
    defaultValues: {
      name: '',
      hotRetentionDays: 7,
      coldRetentionDays: 90,
    },
  })

  useEffect(() => {
    if (!currentTenant) {
      setLoading(false)
      return
    }

    let cancelled = false

    async function loadTenant() {
      try {
        const data = await tenantService.getTenantById(currentTenant!.id)
        if (!cancelled) {
          setTenant(data)
          setDomains(data.domains)
          form.reset({
            name: data.name,
            hotRetentionDays: data.hotRetentionDays,
            coldRetentionDays: data.coldRetentionDays,
          })
        }
      } catch {
        if (!cancelled) {
          toast.error('Failed to load organization details')
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    loadTenant()
    return () => { cancelled = true }
  }, [currentTenant, form])

  const handleSave = async (data: UpdateTenantFormData) => {
    if (!tenant || !hasPermission('tenant:update')) return

    const nameChanged = data.name !== tenant.name
    const domainsChanged = JSON.stringify([...domains].sort()) !== JSON.stringify([...tenant.domains].sort())
    const hotRetentionChanged = data.hotRetentionDays !== tenant.hotRetentionDays
    const coldRetentionChanged = data.coldRetentionDays !== tenant.coldRetentionDays

    if (!nameChanged && !domainsChanged && !hotRetentionChanged && !coldRetentionChanged) {
      toast.info('No changes to save')
      return
    }

    setSaving(true)
    try {
      const updated = await tenantService.updateTenant(tenant.id, {
        ...data,
        domains,
      })
      setTenant(updated)
      dispatch(setCurrentTenant(updated))
      toast.success('Organization updated successfully')
    } catch {
      toast.error('Failed to update organization')
    } finally {
      setSaving(false)
    }
  }

  const handleAddDomain = () => {
    const trimmed = newDomain.trim()
    if (trimmed && !domains.includes(trimmed)) {
      setDomains([...domains, trimmed])
      setNewDomain('')
    }
  }

  const handleRemoveDomain = (domain: string) => {
    setDomains(domains.filter((d) => d !== domain))
  }

  const handleDelete = async () => {
    if (!tenant || confirmName !== tenant.name) return

    setDeleting(true)
    try {
      await tenantService.deleteTenant(tenant.id)
      toast.success('Organization deleted')
      navigate('/')
    } catch {
      toast.error('Failed to delete organization')
    } finally {
      setDeleting(false)
    }
  }

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-48" />
        <Skeleton className="h-64 w-full" />
      </div>
    )
  }

  if (!tenant) {
    return (
      <p className="text-muted-foreground">No organization selected</p>
    )
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="General Settings"
        description="Manage your organization settings"
      />

      {/* Organization Details Form */}
      <Card>
        <CardHeader>
          <CardTitle>Organization Details</CardTitle>
          <CardDescription>Update your organization information</CardDescription>
        </CardHeader>
        <CardContent>
          <FormProvider {...form}>
            <form onSubmit={form.handleSubmit(handleSave)} className="space-y-4">
              <FormField
                name="name"
                label="Organization Name"
                placeholder="Enter organization name"
              />

              <PermissionGate permission="tenant:update" behavior="disable">
                <div className="flex justify-end">
                  <Button type="submit" disabled={saving}>
                    {saving && <Loader2 className="mr-2 h-4 w-4 animate-spin" />}
                    Save Changes
                  </Button>
                </div>
              </PermissionGate>
            </form>
          </FormProvider>
        </CardContent>
      </Card>

      {/* Domain Management */}
      <Card>
        <CardHeader>
          <CardTitle>Domains</CardTitle>
          <CardDescription>Manage domains associated with this organization</CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="flex gap-2">
            <Input
              value={newDomain}
              onChange={(e) => setNewDomain(e.target.value)}
              placeholder="example.com"
              onKeyDown={(e) => {
                if (e.key === 'Enter') {
                  e.preventDefault()
                  handleAddDomain()
                }
              }}
            />
            <Button type="button" variant="outline" onClick={handleAddDomain}>
              <Plus className="mr-2 h-4 w-4" />
              Add
            </Button>
          </div>

          {domains.length > 0 ? (
            <ul className="space-y-2" role="list">
              {domains.map((domain) => (
                <li key={domain} className="flex items-center justify-between rounded-md border px-3 py-2">
                  <span className="text-sm">{domain}</span>
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    onClick={() => handleRemoveDomain(domain)}
                    aria-label={`Remove ${domain}`}
                  >
                    <X className="h-4 w-4" />
                  </Button>
                </li>
              ))}
            </ul>
          ) : (
            <p className="text-sm text-muted-foreground">No domains configured</p>
          )}
        </CardContent>
      </Card>

      {/* Data Retention */}
      <Card>
        <CardHeader>
          <CardTitle>Data Retention</CardTitle>
          <CardDescription>Configure how long logs are retained in each storage tier</CardDescription>
        </CardHeader>
        <CardContent>
          <FormProvider {...form}>
            <form onSubmit={form.handleSubmit(handleSave)} className="space-y-4">
              <FormField
                name="hotRetentionDays"
                label="Hot Retention (Days)"
                description="How many days logs stay searchable in OpenSearch"
                type="number"
                placeholder="7"
                min={1}
                max={365}
              />
              <FormField
                name="coldRetentionDays"
                label="Cold Retention (Days)"
                description="How many days logs are kept in cold storage archive"
                type="number"
                placeholder="90"
                min={1}
                max={3650}
              />

              <PermissionGate permission="tenant:update" behavior="disable">
                <div className="flex justify-end">
                  <Button type="submit" disabled={saving}>
                    {saving && <Loader2 className="mr-2 h-4 w-4 animate-spin" />}
                    Save Changes
                  </Button>
                </div>
              </PermissionGate>
            </form>
          </FormProvider>
        </CardContent>
      </Card>

      {/* Danger Zone */}
      <PermissionGate permission="tenant:delete">
        <Card className="border-destructive/50">
          <CardHeader>
            <CardTitle className="text-destructive">Danger Zone</CardTitle>
            <CardDescription>
              Irreversible actions for this organization
            </CardDescription>
          </CardHeader>
          <CardContent>
            {showDeleteConfirm ? (
              <div className="space-y-4">
                <p className="text-sm">
                  Type <strong>{tenant.name}</strong> to confirm deletion:
                </p>
                <Input
                  value={confirmName}
                  onChange={(e) => setConfirmName(e.target.value)}
                  placeholder="Organization name"
                />
                <div className="flex gap-2">
                  <Button
                    variant="destructive"
                    disabled={confirmName !== tenant.name || deleting}
                    onClick={handleDelete}
                  >
                    {deleting && <Loader2 className="mr-2 h-4 w-4 animate-spin" />}
                    Delete Organization
                  </Button>
                  <Button
                    variant="outline"
                    onClick={() => {
                      setShowDeleteConfirm(false)
                      setConfirmName('')
                    }}
                  >
                    Cancel
                  </Button>
                </div>
              </div>
            ) : (
              <Button
                variant="destructive"
                onClick={() => setShowDeleteConfirm(true)}
              >
                <Trash2 className="mr-2 h-4 w-4" />
                Delete Organization
              </Button>
            )}
          </CardContent>
        </Card>
      </PermissionGate>
    </div>
  )
}
