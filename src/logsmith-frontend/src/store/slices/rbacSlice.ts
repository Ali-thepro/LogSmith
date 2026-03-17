import { createSlice, createAsyncThunk, type PayloadAction } from '@reduxjs/toolkit'
import type { PermissionResponse, RoleResponse } from '@/types'

export interface RbacState {
  permissions: string[]
  roles: string[]
  roleDetails: RoleResponse[]
  allPermissions: PermissionResponse[]
  tenantRoles: RoleResponse[]
  status: 'idle' | 'loading' | 'succeeded' | 'failed'
  allPermissionsStatus: 'idle' | 'loading' | 'succeeded' | 'failed'
  tenantRolesStatus: 'idle' | 'loading' | 'succeeded' | 'failed'
  error: string | null
  lastRefreshedAt: number | null
}

const initialState: RbacState = {
  permissions: [],
  roles: [],
  roleDetails: [],
  allPermissions: [],
  tenantRoles: [],
  status: 'idle',
  allPermissionsStatus: 'idle',
  tenantRolesStatus: 'idle',
  error: null,
  lastRefreshedAt: null,
}

export const fetchUserPermissions = createAsyncThunk(
  'rbac/fetchUserPermissions',
  async (_, { rejectWithValue }) => {
    try {
      const { roleService } = await import('@/lib/api/services/role.service')
      return await roleService.getUserPermissions()
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Failed to fetch permissions'
      return rejectWithValue(message)
    }
  }
)

export const fetchAllPermissions = createAsyncThunk(
  'rbac/fetchAllPermissions',
  async (_, { rejectWithValue }) => {
    try {
      const { roleService } = await import('@/lib/api/services/role.service')
      return await roleService.getAllPermissions()
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Failed to fetch all permissions'
      return rejectWithValue(message)
    }
  }
)

export const fetchTenantRoles = createAsyncThunk(
  'rbac/fetchTenantRoles',
  async (_, { rejectWithValue }) => {
    try {
      const { roleService } = await import('@/lib/api/services/role.service')
      return await roleService.getTenantRoles()
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Failed to fetch tenant roles'
      return rejectWithValue(message)
    }
  }
)

const rbacSlice = createSlice({
  name: 'rbac',
  initialState,
  reducers: {
    setJwtPermissions: (
      state,
      action: PayloadAction<{ permissions: string[]; roles: string[] }>
    ) => {
      return {
        ...state,
        permissions: action.payload.permissions,
        roles: action.payload.roles,
      }
    },
    removeTenantRole: (state, action: PayloadAction<string>) => {
      return {
        ...state,
        tenantRoles: state.tenantRoles.filter((r) => r.id !== action.payload),
      }
    },
    clearRbac: () => {
      return { ...initialState }
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchUserPermissions.pending, (state) => {
        // Only show loading on initial fetch, not on background refreshes
        const nextStatus = state.status === 'succeeded' ? 'succeeded' : 'loading'
        return { ...state, status: nextStatus, error: null }
      })
      .addCase(fetchUserPermissions.fulfilled, (state, action) => {
        return {
          ...state,
          permissions: action.payload.effectivePermissions,
          roles: action.payload.roles.map((r) => r.name),
          roleDetails: action.payload.roles,
          status: 'succeeded',
          error: null,
          lastRefreshedAt: Date.now(),
        }
      })
      .addCase(fetchUserPermissions.rejected, (state, action) => {
        return {
          ...state,
          permissions: [],
          roles: [],
          roleDetails: [],
          status: 'failed',
          error: action.payload as string,
        }
      })
      .addCase(fetchAllPermissions.pending, (state) => {
        return { ...state, allPermissionsStatus: 'loading' }
      })
      .addCase(fetchAllPermissions.fulfilled, (state, action) => {
        return {
          ...state,
          allPermissions: action.payload,
          allPermissionsStatus: 'succeeded',
        }
      })
      .addCase(fetchAllPermissions.rejected, (state) => {
        return { ...state, allPermissionsStatus: 'failed' }
      })
      .addCase(fetchTenantRoles.pending, (state) => {
        return { ...state, tenantRolesStatus: 'loading' }
      })
      .addCase(fetchTenantRoles.fulfilled, (state, action) => {
        return {
          ...state,
          tenantRoles: action.payload,
          tenantRolesStatus: 'succeeded',
        }
      })
      .addCase(fetchTenantRoles.rejected, (state) => {
        return { ...state, tenantRolesStatus: 'failed' }
      })
      // Re-parse on tenant switch
      .addCase('tenant/setCurrentTenant', (state) => {
        return {
          ...state,
          status: 'idle',
          tenantRolesStatus: 'idle',
          allPermissionsStatus: 'idle',
        }
      })
  },
})

export const { setJwtPermissions, removeTenantRole, clearRbac } = rbacSlice.actions
export default rbacSlice.reducer
