import { useEffect, useRef } from 'react'
import { useAppDispatch } from '@/store'
import { fetchUserPermissions } from '@/store/slices/rbacSlice'

const REFRESH_INTERVAL_MS = 5 * 60 * 1000

export function useRbacRefresh(tenantId: string | null) {
  const dispatch = useAppDispatch()
  const intervalRef = useRef<ReturnType<typeof setInterval> | null>(null)

  useEffect(() => {
    if (!tenantId) return

    const startInterval = () => {
      if (intervalRef.current) {
        clearInterval(intervalRef.current)
      }
      intervalRef.current = setInterval(() => {
        dispatch(fetchUserPermissions())
      }, REFRESH_INTERVAL_MS)
    }

    startInterval()

    return () => {
      if (intervalRef.current) {
        clearInterval(intervalRef.current)
      }
    }
  }, [tenantId, dispatch])
}
