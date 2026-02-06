import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { Provider } from 'react-redux'
import { PersistGate } from 'redux-persist/integration/react'
import { AuthProvider } from 'react-oauth2-code-pkce'
import { store, persistor } from '@/store'
import { authConfig } from '@/config/auth'
import { ThemeProvider } from '@/components/providers/ThemeProvider'
import { SidebarProvider } from '@/components/providers/SidebarProvider'
import App from './App'
import '@radix-ui/themes/styles.css'
import './index.css'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <Provider store={store}>
      <PersistGate loading={null} persistor={persistor}>
        <AuthProvider authConfig={authConfig}>
          <BrowserRouter>
            <ThemeProvider>
              <SidebarProvider>
                <App />
              </SidebarProvider>
            </ThemeProvider>
          </BrowserRouter>
        </AuthProvider>
      </PersistGate>
    </Provider>
  </StrictMode>
)
