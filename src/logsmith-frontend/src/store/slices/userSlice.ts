import { createSlice, createAsyncThunk, type PayloadAction } from '@reduxjs/toolkit'
import type { User } from '@/types'

export interface UserState {
  data: User | null
  status: 'idle' | 'loading' | 'succeeded' | 'failed'
  error: string | null
  tokenExpiry: number | null
}

const initialState: UserState = {
  data: null,
  status: 'idle',
  error: null,
  tokenExpiry: null,
}

export const fetchCurrentUser = createAsyncThunk(
  'user/fetchCurrentUser',
  async (_, { rejectWithValue }) => {
    try {
      const { userService } = await import('@/lib/api/services/user.service')
      return await userService.getCurrentUser()
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Failed to fetch user'
      return rejectWithValue(message)
    }
  }
)

const userSlice = createSlice({
  name: 'user',
  initialState,
  reducers: {
    setUser: (state, action: PayloadAction<User>) => {
      return {
        ...state,
        data: action.payload,
        status: 'succeeded',
        error: null,
      }
    },
    clearUser: () => {
      return { ...initialState }
    },
    setUserError: (state, action: PayloadAction<string>) => {
      return {
        ...state,
        status: 'failed',
        error: action.payload,
      }
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchCurrentUser.pending, (state) => {
        return {
          ...state,
          status: 'loading',
          error: null,
        }
      })
      .addCase(fetchCurrentUser.fulfilled, (state, action) => {
        return {
          ...state,
          data: action.payload,
          status: 'succeeded',
          error: null,
        }
      })
      .addCase(fetchCurrentUser.rejected, (state, action) => {
        return {
          ...state,
          status: 'failed',
          error: action.payload as string,
        }
      })
  },
})

export const { setUser, clearUser, setUserError } = userSlice.actions
export default userSlice.reducer
