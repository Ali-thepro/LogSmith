import { useState, useEffect, useCallback } from 'react'
import { useParams, Link } from 'react-router-dom'
import { Loader2, Plus, Settings2, History, Trash2, Copy, Key, ScrollText } from 'lucide-react'
import { toast } from 'sonner'
import { serviceService, parserProfileService, ingestionKeyService } from '@/lib/api/services/service.service'
import { PageHeader } from '@/components/layout/PageHeader'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { Input } from '@/components/ui/input'
import {
  Breadcrumb,
  BreadcrumbItem,
  BreadcrumbLink,
  BreadcrumbList,
  BreadcrumbPage,
  BreadcrumbSeparator,
} from '@/components/ui/breadcrumb'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog'
import { DeleteServiceDialog } from './components/DeleteServiceDialog'
import type { Service, ParserProfile, IngestionKey } from '@/types'

export function ServiceDetailPage() {
  const { serviceId } = useParams<{ serviceId: string }>()
  const [service, setService] = useState<Service | null>(null)
  const [parserProfile, setParserProfile] = useState<ParserProfile | null>(null)
  const [ingestionKeys, setIngestionKeys] = useState<IngestionKey[]>([])
  const [loading, setLoading] = useState(true)
  const [creatingKey, setCreatingKey] = useState(false)
  const [keyName, setKeyName] = useState('')
  const [keyDialogOpen, setKeyDialogOpen] = useState(false)
  const [deletingKeyId, setDeletingKeyId] = useState<string | null>(null)
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)

  const loadData = useCallback(async () => {
    if (!serviceId) return
    try {
      const [svc, keys] = await Promise.all([
        serviceService.getService(serviceId),
        ingestionKeyService.getKeys(serviceId),
      ])
      setService(svc)
      setIngestionKeys(keys)

      if (svc.parserProfileId) {
        const profile = await parserProfileService.getProfile(svc.parserProfileId)
        setParserProfile(profile)
      }
    } catch {
      toast.error('Failed to load service details')
    } finally {
      setLoading(false)
    }
  }, [serviceId])

  useEffect(() => {
    loadData()
  }, [loadData])

  const handleCreateKey = async () => {
    if (!serviceId || !keyName.trim()) return
    setCreatingKey(true)
    try {
      const key = await ingestionKeyService.createKey({ serviceId, name: keyName.trim() })
      setIngestionKeys((prev) => [...prev, key])
      setKeyName('')
      setKeyDialogOpen(false)
      toast.success('Ingestion key created')
    } catch {
      toast.error('Failed to create ingestion key')
    } finally {
      setCreatingKey(false)
    }
  }

  const handleDeleteKey = async (keyId: string) => {
    setDeletingKeyId(keyId)
    try {
      await ingestionKeyService.deleteKey(keyId)
      setIngestionKeys((prev) => prev.filter((k) => k.id !== keyId))
      toast.success('Ingestion key revoked')
    } catch {
      toast.error('Failed to revoke key')
    } finally {
      setDeletingKeyId(null)
    }
  }

  const copyToClipboard = (text: string) => {
    navigator.clipboard.writeText(text)
    toast.success('Copied to clipboard')
  }

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-64" />
        <div className="grid gap-6 lg:grid-cols-2">
          <Skeleton className="h-48" />
          <Skeleton className="h-48" />
        </div>
      </div>
    )
  }

  if (!service) {
    return (
      <div className="flex flex-col items-center justify-center py-16">
        <p className="text-muted-foreground">Service not found</p>
        <Button asChild variant="outline" className="mt-4">
          <Link to="/services">Back to Services</Link>
        </Button>
      </div>
    )
  }

  const displayKey = ingestionKeys.length > 0
    ? ingestionKeys[0].key ?? `${ingestionKeys[0].keyPrefix ?? ''}...`
    : null
  const curlExample = displayKey
    ? `curl -X POST http://localhost:8080/api/logs \\
  -H "Content-Type: application/json" \\
  -H "X-Ingestion-Key: ${displayKey}" \\
  -d '{"message": "Hello from ${service.name}"}'`
    : 'Create an ingestion key first to get started.'

  return (
    <div className="space-y-6">
      <Breadcrumb>
        <BreadcrumbList>
          <BreadcrumbItem>
            <BreadcrumbLink asChild>
              <Link to="/services">Services</Link>
            </BreadcrumbLink>
          </BreadcrumbItem>
          <BreadcrumbSeparator />
          <BreadcrumbItem>
            <BreadcrumbPage>{service.name}</BreadcrumbPage>
          </BreadcrumbItem>
        </BreadcrumbList>
      </Breadcrumb>

      <PageHeader
        title={service.name}
        description={service.description || 'No description'}
      />

      <div className="flex gap-2">
        <Button asChild variant="outline">
          <Link to={`/logs/${serviceId}`}>
            <ScrollText className="h-4 w-4" />
            View Logs
          </Link>
        </Button>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        {/* Parser Profile Card */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <Settings2 className="h-5 w-5" />
              Parser Profile
            </CardTitle>
            <CardDescription>
              Configure how raw logs are parsed into structured fields
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            {parserProfile ? (
              <>
                <div className="flex items-center gap-2 flex-wrap">
                  <Badge>{parserProfile.format}</Badge>
                  <Badge variant="outline">v{parserProfile.version}</Badge>
                  <span className="text-sm text-muted-foreground">
                    {parserProfile.name}
                  </span>
                </div>
                <div className="flex gap-2">
                  <Button asChild>
                    <Link to={`/services/${serviceId}/parser`}>
                      <Settings2 className="h-4 w-4" />
                      Configure Parser
                    </Link>
                  </Button>
                  <Button asChild variant="outline">
                    <Link to={`/services/${serviceId}/parser/history`}>
                      <History className="h-4 w-4" />
                      History
                    </Link>
                  </Button>
                </div>
              </>
            ) : (
              <>
                <p className="text-sm text-muted-foreground">
                  No parser configured yet. Set up a parser to transform raw logs into structured data.
                </p>
                <Button asChild>
                  <Link to={`/services/${serviceId}/parser`}>
                    <Plus className="h-4 w-4" />
                    Configure Parser
                  </Link>
                </Button>
              </>
            )}
          </CardContent>
        </Card>

        {/* Ingestion Keys Card */}
        <Card>
          <CardHeader>
            <div className="flex items-center justify-between">
              <div>
                <CardTitle className="flex items-center gap-2">
                  <Key className="h-5 w-5" />
                  Ingestion Keys
                </CardTitle>
                <CardDescription>
                  API keys for sending logs to this service
                </CardDescription>
              </div>
              <Dialog open={keyDialogOpen} onOpenChange={setKeyDialogOpen}>
                <DialogTrigger asChild>
                  <Button size="sm" variant="outline">
                    <Plus className="h-4 w-4" />
                    Add Key
                  </Button>
                </DialogTrigger>
                <DialogContent>
                  <DialogHeader>
                    <DialogTitle>Create Ingestion Key</DialogTitle>
                    <DialogDescription>
                      This key will be used to authenticate log ingestion requests.
                    </DialogDescription>
                  </DialogHeader>
                  <div className="space-y-4">
                    <Input
                      placeholder="Key name (e.g., production, staging)"
                      value={keyName}
                      onChange={(e) => setKeyName(e.target.value)}
                    />
                  </div>
                  <DialogFooter>
                    <Button variant="outline" onClick={() => setKeyDialogOpen(false)}>
                      Cancel
                    </Button>
                    <Button onClick={handleCreateKey} disabled={creatingKey || !keyName.trim()}>
                      {creatingKey && <Loader2 className="h-4 w-4 animate-spin" />}
                      Create Key
                    </Button>
                  </DialogFooter>
                </DialogContent>
              </Dialog>
            </div>
          </CardHeader>
          <CardContent>
            {ingestionKeys.length === 0 ? (
              <p className="text-sm text-muted-foreground">
                No ingestion keys yet. Create one to start sending logs.
              </p>
            ) : (
              <div className="space-y-3">
                {ingestionKeys.map((ik) => (
                  <div key={ik.id} className="flex items-center gap-2 rounded-md border p-3">
                    <div className="flex-1 min-w-0">
                      <p className="text-sm font-medium">{ik.name}</p>
                      <p className="text-xs text-muted-foreground font-mono truncate">
                        {ik.key ?? `${ik.keyPrefix ?? ''}...`}
                      </p>
                    </div>
                    <Button
                      variant="ghost"
                      size="icon-xs"
                      onClick={() => copyToClipboard(ik.key ?? `${ik.keyPrefix ?? ''}...`)}
                      title="Copy key"
                    >
                      <Copy className="h-3 w-3" />
                    </Button>
                    <Button
                      variant="ghost"
                      size="icon-xs"
                      onClick={() => handleDeleteKey(ik.id)}
                      disabled={deletingKeyId === ik.id}
                      title="Revoke key"
                    >
                      {deletingKeyId === ik.id ? (
                        <Loader2 className="h-3 w-3 animate-spin" />
                      ) : (
                        <Trash2 className="h-3 w-3" />
                      )}
                    </Button>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Ingestion Instructions */}
      <Card>
        <CardHeader>
          <CardTitle>Ingestion Instructions</CardTitle>
          <CardDescription>
            Send logs to this service using the following curl command
          </CardDescription>
        </CardHeader>
        <CardContent>
          <div className="relative">
            <pre className="rounded-md bg-muted p-4 text-sm font-mono overflow-x-auto whitespace-pre-wrap">
              {curlExample}
            </pre>
            {ingestionKeys.length > 0 && (
              <Button
                variant="ghost"
                size="icon-xs"
                className="absolute top-2 right-2"
                onClick={() => copyToClipboard(curlExample)}
              >
                <Copy className="h-3 w-3" />
              </Button>
            )}
          </div>
        </CardContent>
      </Card>

      {/* Danger Zone */}
      <Card className="border-destructive/40">
        <CardHeader>
          <CardTitle className="text-destructive">Danger Zone</CardTitle>
          <CardDescription>
            Permanently delete this service and all of its configuration.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <Button
            variant="destructive"
            onClick={() => setDeleteDialogOpen(true)}
          >
            <Trash2 className="h-4 w-4" />
            Delete Service
          </Button>
        </CardContent>
      </Card>

      <DeleteServiceDialog
        serviceId={service.id}
        serviceName={service.name}
        open={deleteDialogOpen}
        onOpenChange={setDeleteDialogOpen}
      />
    </div>
  )
}
