import { ArrowUpDown, WrapText, Clock, Download, ZoomOut, RefreshCw } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Toggle } from '@/components/ui/toggle'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import {
  Tooltip,
  TooltipContent,
  TooltipProvider,
  TooltipTrigger,
} from '@/components/ui/tooltip'
import { cn } from '@/lib/utils'

interface LogsToolbarProps {
  sortOrder: 'asc' | 'desc'
  onToggleSortOrder: () => void
  wrapLines: boolean
  onToggleWrapLines: () => void
  displayMs: boolean
  onToggleDisplayMs: () => void
  onDownload: (format: 'json' | 'csv') => void
  brushActive: boolean
  onResetBrush: () => void
  onRefresh: () => void
  totalHits: number
  tookMs: number
}

export function LogsToolbar({
  sortOrder,
  onToggleSortOrder,
  wrapLines,
  onToggleWrapLines,
  displayMs,
  onToggleDisplayMs,
  onDownload,
  brushActive,
  onResetBrush,
  onRefresh,
  totalHits,
  tookMs,
}: LogsToolbarProps) {
  return (
    <TooltipProvider delayDuration={300}>
      <div className="flex items-center gap-1 px-3 py-1 border-b border-border shrink-0">
        <Tooltip>
          <TooltipTrigger asChild>
            <Button variant="ghost" size="sm" className="h-7 w-7 p-0" onClick={onToggleSortOrder}>
              <ArrowUpDown className="h-3.5 w-3.5" />
            </Button>
          </TooltipTrigger>
          <TooltipContent>
            {sortOrder === 'desc' ? 'Sort oldest first' : 'Sort newest first'}
          </TooltipContent>
        </Tooltip>

        <Tooltip>
          <TooltipTrigger asChild>
            <Toggle
              size="sm"
              pressed={wrapLines}
              onPressedChange={onToggleWrapLines}
              className={cn('h-7 w-7 p-0', wrapLines && 'bg-primary/20 text-primary border border-primary/30')}
            >
              <WrapText className="h-3.5 w-3.5" />
            </Toggle>
          </TooltipTrigger>
          <TooltipContent>Wrap lines</TooltipContent>
        </Tooltip>

        <Tooltip>
          <TooltipTrigger asChild>
            <Toggle
              size="sm"
              pressed={displayMs}
              onPressedChange={onToggleDisplayMs}
              className={cn('h-7 w-7 p-0', displayMs && 'bg-primary/20 text-primary border border-primary/30')}
            >
              <Clock className="h-3.5 w-3.5" />
            </Toggle>
          </TooltipTrigger>
          <TooltipContent>Show milliseconds</TooltipContent>
        </Tooltip>

        <DropdownMenu>
          <Tooltip>
            <TooltipTrigger asChild>
              <DropdownMenuTrigger asChild>
                <Button variant="ghost" size="sm" className="h-7 w-7 p-0">
                  <Download className="h-3.5 w-3.5" />
                </Button>
              </DropdownMenuTrigger>
            </TooltipTrigger>
            <TooltipContent>Download logs</TooltipContent>
          </Tooltip>
          <DropdownMenuContent align="start">
            <DropdownMenuItem onClick={() => onDownload('json')}>JSON</DropdownMenuItem>
            <DropdownMenuItem onClick={() => onDownload('csv')}>CSV</DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>

        <div className="w-px h-4 bg-border mx-1" />

        {brushActive && (
          <Tooltip>
            <TooltipTrigger asChild>
              <Button variant="ghost" size="sm" className="h-7 gap-1 px-2 text-xs text-primary" onClick={onResetBrush}>
                <ZoomOut className="h-3.5 w-3.5" />
                Reset zoom
              </Button>
            </TooltipTrigger>
            <TooltipContent>Clear zoom selection</TooltipContent>
          </Tooltip>
        )}

        <Tooltip>
          <TooltipTrigger asChild>
            <Button variant="ghost" size="sm" className="h-7 w-7 p-0" onClick={onRefresh}>
              <RefreshCw className="h-3.5 w-3.5" />
            </Button>
          </TooltipTrigger>
          <TooltipContent>Refresh data</TooltipContent>
        </Tooltip>

        <span className="ml-auto text-xs text-muted-foreground">
          {(totalHits ?? 0).toLocaleString()} hits in {tookMs ?? 0}ms
        </span>
      </div>
    </TooltipProvider>
  )
}
