import { useState, useEffect, useRef, useMemo, useCallback } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { useForm, useFieldArray, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Trash2, Plus, Loader2, Save } from 'lucide-react'
import { toast } from 'sonner'
import { alertService } from '@/lib/api/services/alert.service'
import { serviceService, parserProfileService } from '@/lib/api/services/service.service'
import { createAlertRuleSchema, type CreateAlertRuleFormData } from '@/lib/validations/alert'
import { PageHeader } from '@/components/layout/PageHeader'
import { Card, CardContent } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { Label } from '@/components/ui/label'
import { VirtualizedCombobox } from '@/components/ui/virtualized-combobox'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import { QueryEditor } from './components/QueryEditor'
import { DurationPicker } from './components/DurationPicker'
import type { Service } from '@/types'

export function AlertRuleFormPage() {
  const { id } = useParams()
  const isEditMode = Boolean(id)
  const navigate = useNavigate()

  const [services, setServices] = useState<Service[]>([])
  const [fields, setFields] = useState<string[]>([])
  const [fieldsLoading, setFieldsLoading] = useState(false)
  const [noProfile, setNoProfile] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  type Snapshot = string
  const savedSnapshot = useRef<Snapshot | null>(null)

  const form = useForm<CreateAlertRuleFormData>({
    resolver: zodResolver(createAlertRuleSchema),
    defaultValues: {
      name: '',
      description: '',
      type: 'THRESHOLD',
      serviceId: '__all__',
      query: '',
      threshold: 100,
      windowSeconds: 300,
      cooldownSeconds: 900,
      channels: [{ type: 'EMAIL', target: '' }],
    },
  })

  const { fields: channelFields, append, remove } = useFieldArray({
    control: form.control,
    name: 'channels',
  })

  const alertType = form.watch('type')
  const selectedServiceId = form.watch('serviceId')

  const formValues = form.watch()
  const currentSnapshot = useMemo(() => JSON.stringify(formValues), [formValues])
  const isDirty = savedSnapshot.current !== null && currentSnapshot !== savedSnapshot.current

  const captureSnapshot = useCallback(() => {
    savedSnapshot.current = JSON.stringify(form.getValues())
  }, [form])

  const serviceOptions = useMemo(() => [
    { value: '__all__', label: 'All Services' },
    ...services.map(s => ({ value: s.id, label: s.name })),
  ], [services])

  const loadServices = useCallback(async () => {
    try {
      const loadedServices = await serviceService.getServices()
      setServices(loadedServices)
    } catch {
      setServices([])
    }
  }, [])

  const loadFields = useCallback(async () => {
    if (!selectedServiceId || selectedServiceId === '__all__') {
      setFields([])
      setNoProfile(false)
      return
    }
    const service = services.find(s => s.id === selectedServiceId)
    if (!service?.parserProfileId) {
      setFields([])
      setNoProfile(true)
      return
    }
    setFieldsLoading(true)
    setNoProfile(false)
    try {
      const profile = await parserProfileService.getProfile(service.parserProfileId)
      setFields(profile.extractedFields ?? [])
    } catch {
      setFields([])
    } finally {
      setFieldsLoading(false)
    }
  }, [selectedServiceId, services])

  const loadRule = useCallback(async () => {
    if (!id) {
      captureSnapshot()
      return
    }

    try {
      const rule = await alertService.getAlertRule(id)
      form.reset({
        name: rule.name,
        description: rule.description ?? '',
        type: rule.type,
        serviceId: rule.serviceId ?? '__all__',
        query: rule.query,
        threshold: rule.threshold ?? undefined,
        windowSeconds: rule.windowSeconds,
        cooldownSeconds: rule.cooldownSeconds,
        channels: rule.channels.map(ch => ({ type: ch.type, target: ch.target })),
      })
      captureSnapshot()
    } catch {
      // Keep existing form values if loading fails.
    }
  }, [id, form, captureSnapshot])

  useEffect(() => {
    void loadServices()
  }, [loadServices])

  useEffect(() => {
    void loadFields()
  }, [loadFields])

  useEffect(() => {
    void loadRule()
  }, [loadRule])

  useEffect(() => {
    if (!isEditMode) captureSnapshot()
  }, [isEditMode, captureSnapshot])

  const onSubmit = async (data: CreateAlertRuleFormData) => {
    setSubmitting(true)
    try {
      const payload = { ...data, serviceId: data.serviceId === '__all__' ? undefined : data.serviceId || undefined }
      if (isEditMode) {
        await alertService.updateAlertRule(id!, payload)
        toast.success('Alert rule updated')
      } else {
        await alertService.createAlertRule(payload)
        toast.success('Alert rule created')
      }
      navigate('/alerts')
    } catch {
      toast.error(isEditMode ? 'Failed to update alert rule' : 'Failed to create alert rule')
    } finally {
      setSubmitting(false)
    }
  }

  const canSave = isEditMode ? isDirty : true

  return (
    <div>
      <PageHeader
        title={isEditMode ? 'Edit Alert Rule' : 'Create Alert Rule'}
      />

      <form onSubmit={form.handleSubmit(onSubmit)}>
        <Card>
          <CardContent className="space-y-6 pt-6">
            <div className="space-y-2">
              <Label htmlFor="name">Name</Label>
              <Input
                id="name"
                placeholder="High Error Rate - Payment API"
                {...form.register('name')}
              />
              {form.formState.errors.name && (
                <p className="text-sm text-destructive">{form.formState.errors.name.message}</p>
              )}
            </div>

            <div className="space-y-2">
              <Label htmlFor="description">Description</Label>
              <Textarea
                id="description"
                placeholder="Optional description"
                {...form.register('description')}
              />
              {form.formState.errors.description && (
                <p className="text-sm text-destructive">{form.formState.errors.description.message}</p>
              )}
            </div>

            <div className="space-y-2">
              <Label>Alert Type</Label>
              <Controller
                name="type"
                control={form.control}
                render={({ field }) => (
                  <RadioGroup
                    value={field.value}
                    onValueChange={field.onChange}
                    className="flex gap-6"
                  >
                    <div className="flex items-center space-x-2">
                      <RadioGroupItem value="THRESHOLD" id="type-threshold" />
                      <Label htmlFor="type-threshold" className="font-normal cursor-pointer">
                        Threshold &mdash; fire when event count exceeds a value
                      </Label>
                    </div>
                    <div className="flex items-center space-x-2">
                      <RadioGroupItem value="SILENCE" id="type-silence" />
                      <Label htmlFor="type-silence" className="font-normal cursor-pointer">
                        Silence &mdash; fire when zero events are found
                      </Label>
                    </div>
                  </RadioGroup>
                )}
              />
            </div>

            <div className="space-y-2">
              <Label>Service</Label>
              <Controller
                name="serviceId"
                control={form.control}
                render={({ field }) => (
                  <VirtualizedCombobox
                    options={serviceOptions}
                    searchPlaceholder="Search services..."
                    value={field.value}
                    onChange={field.onChange}
                    maxVisible={6}
                    className="max-w-sm"
                  />
                )}
              />
            </div>

            <Controller
              name="query"
              control={form.control}
              render={({ field }) => (
                <QueryEditor
                  value={field.value}
                  onChange={field.onChange}
                  fields={fields}
                  isLoadingFields={fieldsLoading}
                  noProfile={noProfile}
                  noService={!selectedServiceId || selectedServiceId === '__all__'}
                  error={form.formState.errors.query?.message}
                />
              )}
            />

            {alertType === 'THRESHOLD' && (
              <div className="space-y-2">
                <Label htmlFor="threshold">Threshold</Label>
                <Input
                  id="threshold"
                  type="number"
                  min={0}
                  {...form.register('threshold', { valueAsNumber: true })}
                />
                {form.formState.errors.threshold && (
                  <p className="text-sm text-destructive">{form.formState.errors.threshold.message}</p>
                )}
              </div>
            )}

            <Controller
              name="windowSeconds"
              control={form.control}
              render={({ field }) => (
                <DurationPicker
                  label="Window Duration"
                  value={field.value}
                  onChange={field.onChange}
                  error={form.formState.errors.windowSeconds?.message}
                />
              )}
            />

            <Controller
              name="cooldownSeconds"
              control={form.control}
              render={({ field }) => (
                <DurationPicker
                  label="Cooldown Duration"
                  value={field.value}
                  onChange={field.onChange}
                  error={form.formState.errors.cooldownSeconds?.message}
                />
              )}
            />

            <div className="space-y-3">
              <Label>Email Channels</Label>
              {channelFields.map((channelField, index) => (
                <div key={channelField.id} className="flex items-center gap-2">
                  <Input
                    type="email"
                    placeholder="alert@example.com"
                    {...form.register(`channels.${index}.target`)}
                    className="flex-1"
                  />
                  {channelFields.length > 1 && (
                    <Button
                      type="button"
                      variant="ghost"
                      size="icon"
                      onClick={() => remove(index)}
                    >
                      <Trash2 className="h-4 w-4" />
                    </Button>
                  )}
                </div>
              ))}
              {form.formState.errors.channels && (
                <p className="text-sm text-destructive">
                  {typeof form.formState.errors.channels === 'object' && 'message' in form.formState.errors.channels
                    ? form.formState.errors.channels.message
                    : Array.isArray(form.formState.errors.channels)
                      ? form.formState.errors.channels.find(c => c?.target)?.target?.message
                      : undefined}
                </p>
              )}
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => append({ type: 'EMAIL', target: '' })}
              >
                <Plus className="h-4 w-4 mr-2" />
                Add Email
              </Button>
            </div>
          </CardContent>
        </Card>

        <div className="flex justify-end gap-3 mt-6">
          <Button type="button" variant="outline" onClick={() => navigate('/alerts')}>
            Cancel
          </Button>
          <Button type="submit" disabled={submitting || !canSave}>
            {submitting ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <Save className="h-4 w-4" />
            )}
            {submitting ? 'Saving...' : isEditMode ? 'Update' : 'Create'}
          </Button>
        </div>
      </form>
    </div>
  )
}
