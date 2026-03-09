import { useEffect, useRef } from 'react'
import { useAuthContext, type IAuthContext } from 'react-oauth2-code-pkce'
import { useAppDispatch, useAppSelector, persistor } from '@/store'
import { fetchCurrentUser, clearUser } from '@/store/slices/userSlice'
import { fetchUserTenants, clearTenants } from '@/store/slices/tenantSlice'
import type { User, TokenData } from '@/types'

export interface UseAuthReturn {
  token: string
  tokenData: TokenData | undefined
  isAuthenticated: boolean
  loginInProgress: boolean
  error: string | null

  user: User | null
  userStatus: 'idle' | 'loading' | 'succeeded' | 'failed'

  logIn: IAuthContext['logIn']
  logOut: () => void
}

export function useAuth(): UseAuthReturn {
  const { token, tokenData, logIn, logOut, loginInProgress, error } =
    useAuthContext()
  const dispatch = useAppDispatch()
  const user = useAppSelector((state) => state.user.data)
  const userStatus = useAppSelector((state) => state.user.status)
  const tenantStatus = useAppSelector((state) => state.tenant.status)

  const isAuthenticated = Boolean(token)

  // Track when a login flow completes (loginInProgress: true -> false).
  // This fires on every session start: initial page load, re-login after expiry, etc.
  // We use this to reset slices so stale rehydrated data is replaced with fresh fetches.
  const prevLoginInProgressRef = useRef(loginInProgress)
  useEffect(() => {
    const wasInProgress = prevLoginInProgressRef.current
    prevLoginInProgressRef.current = loginInProgress

    if (wasInProgress && !loginInProgress && isAuthenticated && tokenData) {
      if (user && user.id !== tokenData.sub) {
        // Different user on same browser — wipe persisted localStorage.
        persistor.purge().catch(() => {})
      }
      // Reset both slices to idle so the fetch effects below re-run with fresh data.
      // This ensures session-expiry re-logins never serve indefinitely stale state.
      dispatch(clearUser())
      dispatch(clearTenants())
    }
  }, [loginInProgress, isAuthenticated, tokenData, user, dispatch])

  useEffect(() => {
    if (isAuthenticated && !user && userStatus === 'idle') {
      dispatch(fetchCurrentUser())
    }
  }, [isAuthenticated, user, userStatus, dispatch])

  useEffect(() => {
    if (isAuthenticated && tenantStatus === 'idle') {
      dispatch(fetchUserTenants())
    }
  }, [isAuthenticated, tenantStatus, dispatch])

  const handleLogOut = async () => {
    // Stop the persistor from listening to further actions
    persistor.pause();

    // Clear Redux memory
    dispatch(clearUser());
    dispatch(clearTenants());

    // Ensure the disk is wiped before we leave the page
    await persistor.purge();

    // Trigger the OAuth/PKCE logout redirect
    logOut();
  };

  return {
    token,
    tokenData: tokenData as TokenData | undefined,
    isAuthenticated,
    loginInProgress,
    error,
    user,
    userStatus,
    logIn,
    logOut: handleLogOut,
  }
}
