import { useState, useEffect } from 'react'
import { VirtualizedCombobox } from '@/components/ui/virtualized-combobox'
import { serviceService } from '@/lib/api/services/service.service'
import type { Service } from '@/types'

interface ServiceSelectorProps {
  selectedServiceId: string
  onServiceChange: (serviceId: string) => void
}

export function ServiceSelector({ selectedServiceId, onServiceChange }: ServiceSelectorProps) {
  const [services, setServices] = useState<Service[]>([])

  useEffect(() => {
    serviceService.getServices()
      .then(setServices)
      .catch(() => {})
  }, [])

  const options = services.map((s) => ({ value: s.id, label: s.name }))

  return (
    <VirtualizedCombobox
      options={options}
      value={selectedServiceId}
      onChange={onServiceChange}
      searchPlaceholder="Select service..."
      className="w-[200px]"
    />
  )
}
