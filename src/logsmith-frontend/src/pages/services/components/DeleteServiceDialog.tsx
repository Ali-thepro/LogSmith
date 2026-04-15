import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Loader2 } from 'lucide-react'
import { toast } from 'sonner'
import { serviceService } from '@/lib/api/services/service.service'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'

interface DeleteServiceDialogProps {
  serviceId: string
  serviceName: string
  open: boolean
  onOpenChange: (open: boolean) => void
}

export function DeleteServiceDialog({
  serviceId,
  serviceName,
  open,
  onOpenChange,
}: DeleteServiceDialogProps) {
  const navigate = useNavigate()
  const [confirmName, setConfirmName] = useState('')
  const [deleting, setDeleting] = useState(false)

  const matches = confirmName.trim() === serviceName

  const handleDelete = async () => {
    if (!matches) return
    setDeleting(true)
    try {
      await serviceService.deleteService(serviceId)
      toast.success(`Service "${serviceName}" deleted`)
      onOpenChange(false)
      navigate('/services')
    } catch {
      toast.error('Failed to delete service')
    } finally {
      setDeleting(false)
    }
  }

  const handleOpenChange = (next: boolean) => {
    if (!next) setConfirmName('')
    onOpenChange(next)
  }

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Delete service</DialogTitle>
          <DialogDescription>
            This will permanently delete the service, its parser profile, and
            its ingestion keys. Logs already indexed will NOT be deleted.
          </DialogDescription>
        </DialogHeader>
        <div className="space-y-2">
          <Label htmlFor="confirm-service-name">
            Type <span className="font-mono font-semibold">{serviceName}</span>{' '}
            to confirm
          </Label>
          <Input
            id="confirm-service-name"
            value={confirmName}
            onChange={(e) => setConfirmName(e.target.value)}
            autoComplete="off"
          />
        </div>
        <DialogFooter>
          <Button variant="outline" onClick={() => handleOpenChange(false)}>
            Cancel
          </Button>
          <Button
            variant="destructive"
            onClick={handleDelete}
            disabled={!matches || deleting}
          >
            {deleting && <Loader2 className="h-4 w-4 animate-spin" />}
            Delete service
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
