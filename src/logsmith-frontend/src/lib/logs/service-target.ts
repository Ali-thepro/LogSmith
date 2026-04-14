const RESTORE_PREFIX = 'restore:'

export function toRestoreServiceId(jobId: string): string {
  return `${RESTORE_PREFIX}${jobId}`
}

export function isRestoredIndexServiceId(serviceId: string | undefined | null): boolean {
  return Boolean(serviceId && serviceId.startsWith(RESTORE_PREFIX))
}

export function parseRestoreServiceId(serviceId: string | undefined | null): { isRestore: boolean; jobId?: string } {
  if (!isRestoredIndexServiceId(serviceId)) {
    return { isRestore: false }
  }
  const jobId = serviceId!.slice(RESTORE_PREFIX.length).trim()
  if (!jobId) {
    return { isRestore: false }
  }
  return { isRestore: true, jobId }
}
