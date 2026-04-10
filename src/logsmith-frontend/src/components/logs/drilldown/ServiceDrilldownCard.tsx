import { useState, useEffect, useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import { ArrowRight } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { LogLevelBadge } from '@/components/logs/log-display/LogLevelBadge'
import { searchService } from '@/lib/api/services/search.service'
import { LOG_LEVEL_ORDER } from '@/types'
import type { Service, TimeRange } from '@/types'

interface ServiceDrilldownCardProps {
  service: Service
  timeRange: TimeRange
}

export function ServiceDrilldownCard({ service, timeRange }: ServiceDrilldownCardProps) {
  const navigate = useNavigate()
  const observerRef = useRef<IntersectionObserver | null>(null)
  const cardRef = useRef<HTMLDivElement>(null)
  const [visible, setVisible] = useState(false)

  const [levelDist, setLevelDist] = useState<Record<string, number>>({})
  const [totalCount, setTotalCount] = useState(0)
  const [loading, setLoading] = useState(true)

  // Lazy load via IntersectionObserver
  useEffect(() => {
    const el = cardRef.current
    if (!el) return
    observerRef.current = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          setVisible(true)
          observerRef.current?.disconnect()
        }
      },
      { rootMargin: '200px' }
    )
    observerRef.current.observe(el)
    return () => observerRef.current?.disconnect()
  }, [])

  // Fetch data when visible
  useEffect(() => {
    if (!visible) return

    const controller = new AbortController()
    const req = {
      serviceId: service.id,
      from: timeRange.from,
      to: timeRange.to,
    }

    /* eslint-disable react-hooks/set-state-in-effect -- standard data fetching pattern */
    setLoading(true)

    searchService.getLevelDistribution(req, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return
        setLevelDist(res.levels)
        setTotalCount(res.totalCount)
        setLoading(false)
      })
      .catch(() => {
        if (!controller.signal.aborted) setLoading(false)
      })

    return () => controller.abort()
  }, [visible, service.id, timeRange.from, timeRange.to])

  const levelEntries = LOG_LEVEL_ORDER
    .filter((level) => levelDist[level] !== undefined)
    .map((level) => ({ level, count: levelDist[level] }))

  return (
    <div ref={cardRef} className="border border-border rounded-lg bg-card overflow-hidden">
      <div className="flex items-center justify-between px-4 py-2.5 border-b border-border/50">
        <div className="flex items-center gap-3">
          <span className="text-sm font-medium text-foreground">{service.name}</span>
          {!loading && (
            <span className="text-xs text-muted-foreground">
              {totalCount.toLocaleString()} logs
            </span>
          )}
        </div>
        <Button
          variant="ghost"
          size="sm"
          className="h-7 gap-1 text-xs"
          onClick={() => navigate(`/logs/${service.id}`)}
        >
          Show logs
          <ArrowRight className="h-3.5 w-3.5" />
        </Button>
      </div>

      {loading && !visible ? (
        <Skeleton className="h-[48px] w-full" />
      ) : loading ? (
        <div className="h-[48px] flex items-center justify-center">
          <div className="h-4 w-4 border-2 border-muted-foreground/30 border-t-muted-foreground rounded-full animate-spin" />
        </div>
      ) : levelEntries.length === 0 ? (
        <div className="px-4 py-3 text-xs text-muted-foreground">No data</div>
      ) : (
        <div className="flex flex-wrap items-center gap-x-6 gap-y-2 px-4 py-3">
          {levelEntries.map(({ level, count }) => (
            <div key={level} className="flex items-center gap-2">
              <LogLevelBadge level={level} />
              <span className="text-xs font-mono text-muted-foreground">{count.toLocaleString()}</span>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
