import { Routes, Route, Navigate, useNavigate } from 'react-router-dom'
import { AuthGuard } from '@/components/auth/AuthGuard'
import { HomePage } from '@/pages/HomePage'
import { LoginPage } from '@/pages/LoginPage'
import { RegisterPage } from '@/pages/RegisterPage'
import { DashboardPage } from '@/pages/DashboardPage'
import { ServicesListPage } from '@/pages/services/ServicesListPage'
import { ServiceDetailPage } from '@/pages/services/ServiceDetailPage'
import { ParserEditorPage } from '@/pages/services/parser/ParserEditorPage'
import { ParserHistoryPage } from '@/pages/services/parser/ParserHistoryPage'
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
      navigate('/', {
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
        <Route path="/" element={<HomePage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route
          path="/*"
          element={
            <AuthGuard>
              <MainLayout>
                <Routes>
                  <Route path="/dashboard" element={<DashboardPage />} />
                  <Route path="/services" element={<ServicesListPage />} />
                  <Route path="/services/:serviceId" element={<ServiceDetailPage />} />
                  <Route path="/services/:serviceId/parser" element={<ParserEditorPage />} />
                  <Route path="/services/:serviceId/parser/history" element={<ParserHistoryPage />} />
                  <Route path="/settings" element={<SettingsLayout />}>
                    <Route index element={<Navigate to="general" replace />} />
                    <Route path="general" element={<GeneralSettingsPage />} />
                    <Route path="team" element={<TeamPage />} />
                    <Route path="profile" element={<ProfilePage />} />
                  </Route>
                  <Route path="*" element={<Navigate to="/dashboard" replace />} />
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
