import { createTransform } from 'redux-persist'
import type { UserState } from '../slices/userSlice'

export const authTransform = createTransform<UserState, UserState>(
  // inbound (saving to storage)
  (inboundState) => ({
    ...inboundState,
    tokenExpiry: inboundState.tokenExpiry ?? null,
  }),
  // outbound (loading from storage)
  (outboundState) => {
    if (outboundState?.tokenExpiry && Date.now() > outboundState.tokenExpiry) {
      return {
        data: null,
        status: 'idle',
        error: null,
        tokenExpiry: null,
      }
    }
    return outboundState
  }
)
