import { useState, useEffect, useCallback } from 'react'
import { useParams, Link } from 'react-router-dom'
import { History, RotateCcw, GitCompareArrows, Loader2 } from 'lucide-react'
import { toast } from 'sonner'
import { serviceService, parserProfileService } from '@/lib/api/services/service.service'
import { PageHeader } from '@/components/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { Card, CardContent } from '@/components/ui/card'
import { ScrollArea } from '@/components/ui/scroll-area'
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
} from '@/components/ui/dialog'
import type { Service, ParserProfile, ParserProfileHistory } from '@/types'

export function ParserHistoryPage() {
  const { serviceId } = useParams<{ serviceId: string }>()
  const [service, setService] = useState<Service | null>(null)
  const [profile, setProfile] = useState<ParserProfile | null>(null)
  const [history, setHistory] = useState<ParserProfileHistory[]>([])
  const [loading, setLoading] = useState(true)
  const [rollingBack, setRollingBack] = useState(false)
  const [rollbackVersion, setRollbackVersion] = useState<number | null>(null)
  const [compareVersions, setCompareVersions] = useState<[number, number] | null>(null)
  const [selectedForCompare, setSelectedForCompare] = useState<number[]>([])

  const loadData = useCallback(async () => {
    if (!serviceId) return
    try {
      const svc = await serviceService.getService(serviceId)
      setService(svc)

      if (svc.parserProfileId) {
        const [prof, hist] = await Promise.all([
          parserProfileService.getProfile(svc.parserProfileId),
          parserProfileService.getHistory(svc.parserProfileId),
        ])
        setProfile(prof)
        setHistory(hist.sort((a, b) => b.version - a.version))
      }
    } catch {
      toast.error('Failed to load history')
    } finally {
      setLoading(false)
    }
  }, [serviceId])

  useEffect(() => {
    loadData()
  }, [loadData])

  const handleRollback = async (version: number) => {
    if (!profile) return
    setRollingBack(true)
    try {
      await parserProfileService.rollback(profile.id, version)
      toast.success(`Rolled back to version ${version}`)
      setRollbackVersion(null)
      await loadData()
    } catch {
      toast.error('Rollback failed')
    } finally {
      setRollingBack(false)
    }
  }

  const toggleCompareSelection = (version: number) => {
    setSelectedForCompare((prev) => {
      if (prev.includes(version)) return prev.filter((v) => v !== version)
      if (prev.length >= 2) return [prev[1], version]
      return [...prev, version]
    })
  }

  const openCompare = () => {
    if (selectedForCompare.length === 2) {
      const sorted = [...selectedForCompare].sort((a, b) => a - b)
      setCompareVersions([sorted[0], sorted[1]])
    }
  }

  const getVersionConfig = (version: number): string => {
    const entry = history.find((h) => h.version === version)
    if (!entry) return '{}'
    try {
      return JSON.stringify(JSON.parse(entry.parsingRules), null, 2)
    } catch {
      return entry.parsingRules
    }
  }

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-64" />
        <div className="space-y-3">
          {Array.from({ length: 3 }).map((_, i) => (
            <Skeleton key={i} className="h-20" />
          ))}
        </div>
      </div>
    )
  }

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
            <BreadcrumbLink asChild>
              <Link to={`/services/${serviceId}`}>{service?.name ?? 'Service'}</Link>
            </BreadcrumbLink>
          </BreadcrumbItem>
          <BreadcrumbSeparator />
          <BreadcrumbItem>
            <BreadcrumbPage>Parser History</BreadcrumbPage>
          </BreadcrumbItem>
        </BreadcrumbList>
      </Breadcrumb>

      <PageHeader
        title="Parser History"
        description={profile ? `${profile.name} - ${history.length} versions` : 'No parser configured'}
      >
        {selectedForCompare.length === 2 && (
          <Button variant="outline" onClick={openCompare}>
            <GitCompareArrows className="h-4 w-4" />
            Compare v{selectedForCompare[0]} & v{selectedForCompare[1]}
          </Button>
        )}
      </PageHeader>

      {!profile ? (
        <Card>
          <CardContent className="flex flex-col items-center justify-center py-16">
            <History className="h-8 w-8 text-muted-foreground mb-4" />
            <p className="text-sm text-muted-foreground">No parser profile configured yet.</p>
            <Button asChild className="mt-4">
              <Link to={`/services/${serviceId}/parser`}>Configure Parser</Link>
            </Button>
          </CardContent>
        </Card>
      ) : history.length === 0 ? (
        <Card>
          <CardContent className="flex flex-col items-center justify-center py-16">
            <p className="text-sm text-muted-foreground">No version history available.</p>
          </CardContent>
        </Card>
      ) : (
        <div className="space-y-3">
          {history.map((entry) => {
            const isCurrent = entry.version === profile.version
            const isSelectedForCompare = selectedForCompare.includes(entry.version)

            return (
              <Card
                key={entry.id}
                className={`transition-colors ${
                  isSelectedForCompare ? 'ring-2 ring-primary' : ''
                } ${isCurrent ? 'border-primary/50' : ''}`}
              >
                <CardContent className="flex items-center gap-4 py-4">
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2 mb-1">
                      <span className="font-semibold text-sm">v{entry.version}</span>
                      <Badge variant="outline" className="text-xs">{entry.format}</Badge>
                      {isCurrent && <Badge className="text-xs">Current</Badge>}
                    </div>
                    <div className="text-xs text-muted-foreground">
                      <span>Changed by {entry.changedBy}</span>
                      <span className="mx-1.5">·</span>
                      <span>{new Date(entry.createdAt).toLocaleString()}</span>
                    </div>
                  </div>

                  <div className="flex items-center gap-1.5">
                    <Button
                      variant={isSelectedForCompare ? 'default' : 'outline'}
                      size="xs"
                      onClick={() => toggleCompareSelection(entry.version)}
                    >
                      <GitCompareArrows className="h-3 w-3" />
                      {isSelectedForCompare ? 'Selected' : 'Compare'}
                    </Button>
                    {!isCurrent && (
                      <Button
                        variant="outline"
                        size="xs"
                        onClick={() => setRollbackVersion(entry.version)}
                      >
                        <RotateCcw className="h-3 w-3" />
                        Rollback
                      </Button>
                    )}
                  </div>
                </CardContent>
              </Card>
            )
          })}
        </div>
      )}

      {/* Rollback confirmation */}
      <Dialog open={rollbackVersion !== null} onOpenChange={() => setRollbackVersion(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Confirm Rollback</DialogTitle>
            <DialogDescription>
              This will revert the parser configuration to version {rollbackVersion}.
              A new version will be created with the rolled-back configuration.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" onClick={() => setRollbackVersion(null)}>
              Cancel
            </Button>
            <Button
              onClick={() => rollbackVersion !== null && handleRollback(rollbackVersion)}
              disabled={rollingBack}
            >
              {rollingBack && <Loader2 className="h-4 w-4 animate-spin" />}
              Rollback to v{rollbackVersion}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Compare dialog */}
      <Dialog open={compareVersions !== null} onOpenChange={() => setCompareVersions(null)}>
        <DialogContent className="max-w-4xl max-h-[80vh]">
          <DialogHeader>
            <DialogTitle>
              Compare v{compareVersions?.[0]} -&gt; v{compareVersions?.[1]}
            </DialogTitle>
          </DialogHeader>
          <div className="grid grid-cols-2 gap-4 overflow-hidden">
            <div>
              <p className="text-sm font-medium mb-2">Version {compareVersions?.[0]}</p>
              <ScrollArea className="h-[400px] rounded-md border">
                <pre className="p-4 text-xs font-mono whitespace-pre-wrap">
                  {compareVersions && getVersionConfig(compareVersions[0])}
                </pre>
              </ScrollArea>
            </div>
            <div>
              <p className="text-sm font-medium mb-2">Version {compareVersions?.[1]}</p>
              <ScrollArea className="h-[400px] rounded-md border">
                <pre className="p-4 text-xs font-mono whitespace-pre-wrap">
                  {compareVersions && getVersionConfig(compareVersions[1])}
                </pre>
              </ScrollArea>
            </div>
          </div>
        </DialogContent>
      </Dialog>
    </div>
  )
}
