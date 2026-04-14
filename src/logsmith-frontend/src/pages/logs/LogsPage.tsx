import { useState, useEffect, useCallback, useMemo } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { ResizablePanelGroup, ResizablePanel, ResizableHandle } from '@/components/ui/resizable'
import { ServiceSelector } from '@/components/logs/service-selector/ServiceSelector'
import { SearchBar } from '@/components/logs/search-bar/SearchBar'
import { TimeRangePicker } from '@/components/logs/time-range/TimeRangePicker'
import { FilterBar } from '@/components/logs/filters/FilterBar'
import { LogHistogram } from '@/components/logs/histogram/LogHistogram'
import { LevelFilter } from '@/components/logs/level-filter/LevelFilter'
import { LogsToolbar } from '@/components/logs/toolbar/LogsToolbar'
import { LogList } from '@/components/logs/log-display/LogList'
import { VirtualLogList } from '@/components/logs/log-display/VirtualLogList'
import { FieldSidebar } from '@/components/logs/field-sidebar/FieldSidebar'
import { LogsLandingPage } from '@/pages/logs/LogsLandingPage'
import { LiveToggle } from '@/components/logs/live/LiveToggle'
import { NewRowsBadge } from '@/components/logs/live/NewRowsBadge'
import { LiveTailErrorBanner } from '@/components/logs/live/LiveTailErrorBanner'
import { useLogSearchParams } from '@/hooks/logs/useLogSearchParams'
import { useFieldDiscovery } from '@/hooks/logs/useFieldDiscovery'
import { useLogSearch } from '@/hooks/logs/useLogSearch'
import { useHistogram } from '@/hooks/logs/useHistogram'
import { useLevelDistribution } from '@/hooks/logs/useLevelDistribution'
import { computeAutoInterval } from '@/hooks/logs/useAutoInterval'
import { useAutoRefresh } from '@/hooks/logs/useAutoRefresh'
import { useLiveTail } from '@/hooks/logs/useLiveTail'
import { AutoRefreshPicker } from '@/components/logs/time-range/AutoRefreshPicker'
import { retrievalService } from '@/lib/api/services/retrieval.service'
import { isRestoredIndexServiceId, parseRestoreServiceId } from '@/lib/logs/service-target'
import { isRestoredIndex } from '@/lib/utils/isRestoredIndex'
import { activeFiltersToLiveTailFilters } from '@/types/live-tail.types'
import type { ToolbarPreferences, LogEntry, TimeRange } from '@/types'
import type { RetrievalJob } from '@/types'

function downloadBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

function downloadJson(logs: LogEntry[]) {
  const text = JSON.stringify(logs, null, 2)
  downloadBlob(new Blob([text], { type: 'application/json' }), 'logs.json')
}

function downloadCsv(logs: LogEntry[]) {
  const allKeys = new Set<string>()
  for (const log of logs) {
    for (const key of Object.keys(log.fields)) {
      allKeys.add(key)
    }
  }
  const headers = ['timestamp', 'level', 'message', ...Array.from(allKeys)]
  const escape = (val: string) => {
    if (val.includes(',') || val.includes('"') || val.includes('\n')) {
      return `"${val.replace(/"/g, '""')}"`
    }
    return val
  }
  const rows = logs.map((log) =>
    [
      log.timestamp ?? '',
      log.level ?? '',
      log.message ?? '',
      ...Array.from(allKeys).map((k) => String(log.fields[k] ?? '')),
    ].map(escape).join(',')
  )
  const csv = [headers.map(escape).join(','), ...rows].join('\n')
  downloadBlob(new Blob([csv], { type: 'text/csv' }), 'logs.csv')
}

export function LogsPage() {
  const { serviceId } = useParams<{ serviceId: string }>()
  const navigate = useNavigate()
  const [archiveTargets, setArchiveTargets] = useState<Map<string, RetrievalJob>>(new Map())
  const [archiveDetails, setArchiveDetails] = useState<RetrievalJob | null>(null)
  const isArchiveTarget = isRestoredIndexServiceId(serviceId)
  const parsedArchiveTarget = parseRestoreServiceId(serviceId)

  const selectedArchive = serviceId
    ? (archiveTargets.get(serviceId) ?? archiveDetails)
    : archiveDetails
  const archiveBounds = selectedArchive
    ? { from: selectedArchive.from, to: selectedArchive.to }
    : undefined

  const {
    params, aggregationRequest, searchRequest,
    setQuery, setTimeRange,
    toggleLevel, addFieldFilter, removeFieldFilter,
    toggleFieldFilter, negateFieldFilter, setSortOrder, clearAll,
    refresh,
  } = useLogSearchParams({ bounds: archiveBounds })

  // Local query state decoupled from URL - only syncs on submit (Enter)
  const [localQuery, setLocalQuery] = useState(params.query)

  // Sync local query when URL query changes externally (e.g. clearAll)
  useEffect(() => {
    /* eslint-disable react-hooks/set-state-in-effect -- sync local state from URL */
    setLocalQuery(params.query)
    /* eslint-enable react-hooks/set-state-in-effect */
  }, [params.query])

  const handleQuerySubmit = useCallback(() => {
    setQuery(localQuery)
  }, [localQuery, setQuery])

  const interval = computeAutoInterval(
    new Date(params.timeRange.from).getTime(),
    new Date(params.timeRange.to).getTime()
  )

  const { fields, loading: fieldsLoading, error: fieldsError } = useFieldDiscovery(serviceId)
  const search = useLogSearch(searchRequest)
  const histogram = useHistogram(aggregationRequest, interval)
  const levelDist = useLevelDistribution(aggregationRequest)

  // --- Zoom state: toolbox area-select re-fetches with finer interval (Grafana-style) ---
  const [originalRange, setOriginalRange] = useState<TimeRange | null>(null)
  const brushActive = originalRange !== null

  const handleZoomChange = useCallback((from: string, to: string) => {
    if (!originalRange) {
      setOriginalRange(params.timeRange)
    }
    setTimeRange({ from, to, preset: 'custom' })
  }, [originalRange, params.timeRange, setTimeRange])

  const handleResetZoom = useCallback(() => {
    if (originalRange) {
      setTimeRange(originalRange)
    }
    setOriginalRange(null)
  }, [originalRange, setTimeRange])

  const handleTimeRangeChange = useCallback((range: TimeRange) => {
    setOriginalRange(null)
    setTimeRange(range)
  }, [setTimeRange])

  const handleRefresh = useCallback(() => {
    if (isArchiveTarget) return
    setOriginalRange(null)
    refresh()
  }, [isArchiveTarget, refresh])

  const autoRefresh = useAutoRefresh(handleRefresh)

  const [prefs, setPrefs] = useState<ToolbarPreferences>(() => {
    try {
      const stored = localStorage.getItem('logsmith:toolbar-prefs')
      return stored ? JSON.parse(stored) : { wrapLines: false, displayMs: false }
    } catch {
      return { wrapLines: false, displayMs: false }
    }
  })

  useEffect(() => {
    localStorage.setItem('logsmith:toolbar-prefs', JSON.stringify(prefs))
  }, [prefs])

  const handleDownload = useCallback((format: 'json' | 'csv') => {
    if (format === 'json') downloadJson(search.logs)
    else downloadCsv(search.logs)
  }, [search.logs])

  useEffect(() => {
    if (!isArchiveTarget || !parsedArchiveTarget.jobId || archiveTargets.has(serviceId ?? '')) {
      return
    }

    const controller = new AbortController()
    retrievalService.getJob(parsedArchiveTarget.jobId, controller.signal)
      .then((job) => {
        if (controller.signal.aborted) return
        setArchiveDetails(job)
      })
      .catch(() => {
        if (!controller.signal.aborted) {
          setArchiveDetails(null)
        }
      })
    return () => controller.abort()
  }, [archiveTargets, isArchiveTarget, parsedArchiveTarget.jobId, serviceId])

  useEffect(() => {
    if (!isArchiveTarget || !selectedArchive) return
    setTimeRange({
      from: selectedArchive.from,
      to: selectedArchive.to,
      preset: 'custom',
    })
  }, [isArchiveTarget, selectedArchive, setTimeRange])

  // --- Live-tail state (session-local, NOT persisted in URL per D11) ---
  const [liveMode, setLiveMode] = useState(false)
  const [liveExpanded, setLiveExpanded] = useState(false)
  const [scrollToTopSignal, setScrollToTopSignal] = useState(0)
  const restored = isRestoredIndex(serviceId)

  // Reset live mode when switching services or when user lands on restored archive.
  useEffect(() => {
    /* eslint-disable react-hooks/set-state-in-effect -- reset on dependency change */
    setLiveMode(false)
    setLiveExpanded(false)
    /* eslint-enable react-hooks/set-state-in-effect */
  }, [serviceId])

  const liveRequest = useMemo(
    () => ({
      serviceId: serviceId ?? '',
      query: params.query || undefined,
      levels: params.activeLevels.length > 0 ? params.activeLevels : undefined,
      fieldFilters: activeFiltersToLiveTailFilters(params.fieldFilters),
    }),
    [serviceId, params.query, params.activeLevels, params.fieldFilters],
  )

  const live = useLiveTail({
    enabled: liveMode && !!serviceId && !restored,
    request: liveRequest,
    expanded: liveExpanded,
  })

  const handleLiveToggle = useCallback(() => {
    if (restored) return
    setLiveMode((prev) => !prev)
  }, [restored])

  const handleNewRowsBadgeClick = useCallback(() => {
    live.setScrolled(false)
    setLiveExpanded(false)
    live.resume()
    setScrollToTopSignal((n) => n + 1)
  }, [live])

  if (!serviceId) {
    return <LogsLandingPage />
  }

  return (
    <div className="-m-6 flex flex-col" style={{ height: 'calc(100% + 48px)' }}>
      <div className="flex items-center gap-2 px-3 py-2 border-b border-border shrink-0">
        <ServiceSelector
          selectedServiceId={serviceId}
          onServiceChange={(id) => navigate(`/logs/${id}`)}
          onArchiveTargetsChange={setArchiveTargets}
        />
        <SearchBar
          query={localQuery}
          onQueryChange={setLocalQuery}
          onSubmit={handleQuerySubmit}
          fields={fields}
          aggregationRequest={aggregationRequest}
        />
        <TimeRangePicker
          timeRange={params.timeRange}
          onTimeRangeChange={handleTimeRangeChange}
          bounds={archiveBounds}
          hidePresets={isArchiveTarget}
        />
        <AutoRefreshPicker
          interval={autoRefresh.interval}
          onIntervalChange={autoRefresh.setInterval}
          isPaused={autoRefresh.isPaused}
          disabled={isArchiveTarget}
          disabledReason="Live tail unavailable for restored archives — they are static snapshots of past logs."
        {!liveMode && (
          <>
            <TimeRangePicker
              timeRange={params.timeRange}
              onTimeRangeChange={handleTimeRangeChange}
            />
            <AutoRefreshPicker
              interval={autoRefresh.interval}
              onIntervalChange={autoRefresh.setInterval}
              isPaused={autoRefresh.isPaused}
            />
          </>
        )}
        <LiveToggle
          enabled={liveMode}
          disabled={restored}
          disabledReason={
            restored
              ? 'Live tail unavailable for restored archives - they are static snapshots of past logs.'
              : undefined
          }
          onToggle={handleLiveToggle}
        />
      </div>

      <FilterBar
        filters={params.fieldFilters}
        onToggle={toggleFieldFilter}
        onNegate={negateFieldFilter}
        onRemove={removeFieldFilter}
        onClearAll={clearAll}
      />

      <ResizablePanelGroup orientation="horizontal" className="flex-1 min-h-0">
        <ResizablePanel defaultSize={15} minSize={10} className="overflow-hidden">
          <FieldSidebar
            fields={fields}
            loading={fieldsLoading}
            error={fieldsError}
            aggregationRequest={aggregationRequest}
            onAddFilter={addFieldFilter}
            liveMode={liveMode}
          />
        </ResizablePanel>
        <ResizableHandle withHandle />
        <ResizablePanel defaultSize={85} minSize={50}>
          <div className="flex flex-col h-full overflow-hidden">
            {!liveMode && (
              <LogHistogram
                data={histogram.data}
                loading={histogram.loading}
                fromMs={new Date(params.timeRange.from).getTime()}
                toMs={new Date(params.timeRange.to).getTime()}
                interval={interval}
                onZoomChange={handleZoomChange}
                onResetZoom={handleResetZoom}
              />
            )}
            <LevelFilter
              levels={levelDist.levels}
              activeLevels={params.activeLevels}
              onToggleLevel={toggleLevel}
              loading={levelDist.loading}
            />
            {liveMode && (live.status === 'error' || live.status === 'timed-out') && (
              <LiveTailErrorBanner
                kind={live.status === 'timed-out' ? 'timed-out' : 'error'}
                message={live.error ?? ''}
                onReconnect={live.reconnect}
              />
            )}
            <LogsToolbar
              mode={liveMode ? 'live' : 'search'}
              sortOrder={params.sortOrder}
              onToggleSortOrder={() => setSortOrder(params.sortOrder === 'desc' ? 'asc' : 'desc')}
              wrapLines={prefs.wrapLines}
              onToggleWrapLines={() => setPrefs((p) => ({ ...p, wrapLines: !p.wrapLines }))}
              displayMs={prefs.displayMs}
              onToggleDisplayMs={() => setPrefs((p) => ({ ...p, displayMs: !p.displayMs }))}
              onDownload={handleDownload}
              brushActive={brushActive}
              onResetBrush={handleResetZoom}
              onRefresh={handleRefresh}
              totalHits={search.totalHits}
              tookMs={search.tookMs}
              liveStatus={live.status}
              livePaused={live.paused}
              onToggleLivePause={live.togglePause}
              onClearLive={live.clear}
              liveBufferedCount={live.logs.length}
              liveEmittedPerSecond={live.emittedPerSecond}
            />
            <div className="flex-1 min-h-0 relative overflow-hidden">
              {liveMode ? (
                <>
                  <NewRowsBadge
                    pendingCount={live.pendingCount}
                    frozen={live.frozen}
                    onClick={handleNewRowsBadgeClick}
                  />
                  <VirtualLogList
                    logs={live.logs}
                    mode="live"
                    wrapLines={prefs.wrapLines}
                    displayMs={prefs.displayMs}
                    onAddFilter={addFieldFilter}
                    onScrolledChange={live.setScrolled}
                    onExpandedChange={setLiveExpanded}
                    scrollToTopSignal={scrollToTopSignal}
                  />
                </>
              ) : (
                <LogList
                  logs={search.logs}
                  hasMore={search.hasMore}
                  loading={search.loading}
                  loadingMore={search.loadingMore}
                  error={search.error}
                  onLoadMore={search.loadMore}
                  wrapLines={prefs.wrapLines}
                  displayMs={prefs.displayMs}
                  onAddFilter={addFieldFilter}
                />
              )}
            </div>
          </div>
        </ResizablePanel>
      </ResizablePanelGroup>
    </div>
  )
}
