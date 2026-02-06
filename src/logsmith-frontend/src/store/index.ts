import { combineReducers, configureStore } from '@reduxjs/toolkit'
import {
  persistStore,
  persistReducer,
  FLUSH,
  REHYDRATE,
  PAUSE,
  PERSIST,
  PURGE,
  REGISTER,
  type PersistConfig,
} from 'redux-persist'
import storage from 'redux-persist/lib/storage'

import userReducer from './slices/userSlice'
import { authTransform } from './transforms/authTransform'
import tenantReducer from './slices/tenantSlice'

const rootReducer = combineReducers({
  user: userReducer,
  tenant: tenantReducer,
})

type RootReducerState = ReturnType<typeof rootReducer>

const persistConfig: PersistConfig<RootReducerState> = {
  key: 'logsmith',
  version: 1,
  storage,
  whitelist: ['tenant', 'user'],
  transforms: [authTransform],
}

const persistedReducer = persistReducer(persistConfig, rootReducer)

export const store = configureStore({
  reducer: persistedReducer,
  middleware: (getDefaultMiddleware) =>
    getDefaultMiddleware({
      serializableCheck: {
        ignoredActions: [FLUSH, REHYDRATE, PAUSE, PERSIST, PURGE, REGISTER],
      },
    }),
})

export const persistor = persistStore(store)

export type RootState = ReturnType<typeof rootReducer>
export type AppDispatch = typeof store.dispatch

export { useAppDispatch, useAppSelector } from './hooks'
