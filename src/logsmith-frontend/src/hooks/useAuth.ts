import { useEffect } from 'react'
import { useAuthContext, type IAuthContext } from 'react-oauth2-code-pkce'
import { persistor, useAppDispatch, useAppSelector } from '@/store'
import { fetchCurrentUser, clearUser } from '@/store/slices/userSlice'
import { fetchUserTenants, clearTenants } from '@/store/slices/tenantSlice'
import { clearRbac } from '@/store/slices/rbacSlice'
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
    persistor.pause()

    // Clear Redux memory
    dispatch(clearUser())
    dispatch(clearTenants())
    dispatch(clearRbac())

    // Ensure the disk is wiped before we leave the page
    await persistor.purge()

    // Trigger the OAuth/PKCE logout redirect
    logOut()
  }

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
