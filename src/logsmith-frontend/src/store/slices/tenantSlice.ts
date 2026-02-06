import { createSlice, createAsyncThunk, type PayloadAction } from '@reduxjs/toolkit'
import type { Tenant } from '@/types'

export interface TenantState {
  tenants: Tenant[]
  currentTenant: Tenant | null
  status: 'idle' | 'loading' | 'succeeded' | 'failed'
  error: string | null
}

const initialState: TenantState = {
  tenants: [],
  currentTenant: null,
  status: 'idle',
  error: null,
}

export const fetchUserTenants = createAsyncThunk(
  'tenant/fetchUserTenants',
  async (_, { rejectWithValue }) => {
    try {
      const { tenantService } = await import('@/lib/api/services/tenant.service')
      return await tenantService.getUserTenants()
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Failed to fetch tenants'
      return rejectWithValue(message)
    }
  }
)

export const fetchTenantById = createAsyncThunk(
  'tenant/fetchTenantById',
  async (id: string, { rejectWithValue }) => {
    try {
      const { tenantService } = await import('@/lib/api/services/tenant.service')
      return await tenantService.getTenantById(id)
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Failed to fetch tenant'
      return rejectWithValue(message)
    }
  }
)

const tenantSlice = createSlice({
  name: 'tenant',
  initialState,
  reducers: {
    setCurrentTenant: (state, action: PayloadAction<Tenant>) => {
      return {
        ...state,
        currentTenant: action.payload,
      }
    },
    setTenants: (state, action: PayloadAction<Tenant[]>) => {
      return {
        ...state,
        tenants: action.payload,
        status: 'succeeded',
      }
    },
    addTenant: (state, action: PayloadAction<Tenant>) => {
      return {
        ...state,
        tenants: [...state.tenants, action.payload],
      }
    },
    clearTenants: () => {
      return { ...initialState }
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchUserTenants.pending, (state) => {
        return {
          ...state,
          status: 'loading',
          error: null,
        }
      })
      .addCase(fetchUserTenants.fulfilled, (state, action) => {
        const tenants = action.payload
        // Auto-select first tenant if none selected
        const currentTenant = state.currentTenant ?? tenants[0] ?? null
        return {
          ...state,
          tenants,
          currentTenant,
          status: 'succeeded',
          error: null,
        }
      })
      .addCase(fetchUserTenants.rejected, (state, action) => {
        return {
          ...state,
          status: 'failed',
          error: action.payload as string,
        }
      })
      .addCase(fetchTenantById.fulfilled, (state, action) => {
        return {
          ...state,
          currentTenant: action.payload,
        }
      })
  },
})

export const { setCurrentTenant, setTenants, addTenant, clearTenants } = tenantSlice.actions
export default tenantSlice.reducer
