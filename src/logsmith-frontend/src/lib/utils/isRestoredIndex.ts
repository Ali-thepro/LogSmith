// Restored archives (selective retrieval) are surfaced as synthetic serviceIds
// in the URL with a `restore:` prefix. Live tail is unavailable for them because
// they are static snapshots, not active Kafka topics.
//
// Archive-groups support has NOT been implemented yet - this helper is the single
// source of truth the live-tail code path checks (D20). When the archive feature
// lands and the synthetic id shape differs, update this helper and call sites
// will pick up the correct behaviour automatically.
export function isRestoredIndex(serviceId: string | null | undefined): boolean {
  if (!serviceId) return false
  return serviceId.startsWith('restore:')
}
