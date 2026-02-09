import { Routes, Route, Navigate, useNavigate } from 'react-router-dom'
import { AuthGuard } from '@/components/auth/AuthGuard'
import { LoginPage } from '@/pages/LoginPage'
import { RegisterPage } from '@/pages/RegisterPage'
import { DashboardPage } from '@/pages/DashboardPage'
import { SettingsLayout } from '@/pages/settings/SettingsLayout'
import { GeneralSettingsPage } from '@/pages/settings/GeneralSettingsPage'
import { useAuth } from '@/hooks/useAuth'
import { TeamPage } from '@/pages/settings/TeamPage'
import { ProfilePage } from '@/pages/settings/ProfilePage'
import { MainLayout } from '@/components/layout/MainLayout'
import { AuthBridge } from '@/lib/api/AuthBridge'
import { Toaster } from '@/components/ui/sonner'
import { ThemeShortcuts } from '@/components/theme/ThemeShortcuts'
import { useEffect } from 'react'




function App() {
  const { isAuthenticated, error } = useAuth()
  const navigate = useNavigate()

  useEffect(() => {
    if (error && !isAuthenticated) {
      navigate('/login', {
        state: {},
        replace: true,
      })
    }
  }, [error, isAuthenticated, navigate])

  return (
    <>
      <AuthBridge />
      <Toaster />
      <ThemeShortcuts />
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route
          path="/*"
          element={
            <AuthGuard>
              <MainLayout>
                <Routes>
                  <Route path="/" element={<DashboardPage />} />
                  <Route path="/settings" element={<SettingsLayout />}>
                    <Route index element={<Navigate to="general" replace />} />
                    <Route path="general" element={<GeneralSettingsPage />} />
                    <Route path="team" element={<TeamPage />} />
                    <Route path="profile" element={<ProfilePage />} />
                  </Route>
                </Routes>
              </MainLayout>
            </AuthGuard>
          }
        />
      </Routes>
    </>
  )
}

export default App
