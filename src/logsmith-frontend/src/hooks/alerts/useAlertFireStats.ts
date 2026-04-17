import { useEffect, useState } from 'react'
import { alertService, type AlertFireStats } from '@/lib/api/services/alert.service'

export function useAlertFireStats(ruleId: string | undefined) {
  const [state, setState] = useState<{
    data: AlertFireStats | null
    error: string | null
    settledRuleId: string | null
  }>({
    data: null,
    error: null,
    settledRuleId: null,
  })

  useEffect(() => {
    if (!ruleId) return
    const controller = new AbortController()
    const currentRuleId = ruleId
    alertService
      .getRuleFireStats(currentRuleId, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return
        setState({ data: res, error: null, settledRuleId: currentRuleId })
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setState({
          data: null,
          error: err instanceof Error ? err.message : 'Failed to load stats',
          settledRuleId: currentRuleId,
        })
      })
    return () => controller.abort()
  }, [ruleId])

  const data = ruleId && state.settledRuleId === ruleId ? state.data : null
  const loading = Boolean(ruleId) && state.settledRuleId !== ruleId
  const error = ruleId && state.settledRuleId === ruleId ? state.error : null

  return { data, loading, error }
}
