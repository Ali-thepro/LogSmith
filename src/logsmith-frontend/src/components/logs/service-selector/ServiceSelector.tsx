import { VirtualizedCombobox } from '@/components/ui/virtualized-combobox'
import { useArchiveTargets } from '@/hooks/logs/useArchiveTargets'
import { useEffect } from 'react'
import type { RetrievalJob } from '@/types'

interface ServiceSelectorProps {
  selectedServiceId: string
  onServiceChange: (serviceId: string) => void
  onArchiveTargetsChange?: (archivesByTarget: Map<string, RetrievalJob>) => void
  refreshSeed?: number
}

export function ServiceSelector({
  selectedServiceId,
  onServiceChange,
  onArchiveTargetsChange,
  refreshSeed = 0,
}: ServiceSelectorProps) {
  const { options, archivesByTarget } = useArchiveTargets(refreshSeed)

  useEffect(() => {
    onArchiveTargetsChange?.(archivesByTarget)
  }, [archivesByTarget, onArchiveTargetsChange])

  return (
    <VirtualizedCombobox
      options={options}
      value={selectedServiceId}
      onChange={onServiceChange}
      searchPlaceholder="Select service..."
      className="w-[360px]"
    />
  )
}
