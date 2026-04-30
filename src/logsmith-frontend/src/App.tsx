import { Routes, Route, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { AuthGuard } from '@/components/auth/AuthGuard'
import { RbacInitializer } from '@/components/auth/RbacInitializer'
import { PermissionRoute } from '@/components/auth/PermissionRoute'
import { HomePage } from '@/pages/HomePage'
import { LoginPage } from '@/pages/LoginPage'
import { RegisterPage } from '@/pages/RegisterPage'
import { DashboardPage } from '@/pages/DashboardPage'
import { ForbiddenPage } from '@/pages/ForbiddenPage'
import { ServicesListPage } from '@/pages/services/ServicesListPage'
import { ServiceDetailPage } from '@/pages/services/ServiceDetailPage'
import { ParserEditorPage } from '@/pages/services/parser/ParserEditorPage'
import { ParserHistoryPage } from '@/pages/services/parser/ParserHistoryPage'
import { LogsPage } from '@/pages/logs/LogsPage'
import { SelectiveRetrievalPage } from '@/pages/selective-retrieval/SelectiveRetrievalPage'
import { AlertRulesPage } from '@/pages/alerts/AlertRulesPage'
import { AlertRuleFormPage } from '@/pages/alerts/AlertRuleFormPage'
import { AlertRuleDetailPage } from '@/pages/alerts/AlertRuleDetailPage'
import { SettingsLayout } from '@/pages/settings/SettingsLayout'
import { GeneralSettingsPage } from '@/pages/settings/GeneralSettingsPage'
import { useAuth } from '@/hooks/useAuth'
import { TeamPage } from '@/pages/settings/TeamPage'
import { ProfilePage } from '@/pages/settings/ProfilePage'
import { RolesPage } from '@/pages/settings/RolesPage'
import { RoleEditorPage } from '@/pages/settings/RoleEditorPage'
import { MainLayout } from '@/components/layout/MainLayout'
import { AuthBridge } from '@/lib/api/AuthBridge'
import { Toaster } from '@/components/ui/sonner'
import { ThemeShortcuts } from '@/components/theme/ThemeShortcuts'
import { useEffect } from 'react'


function App() {
  const { isAuthenticated, error } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  useEffect(() => {
    // If an auth attempt fails (e.g. Keycloak redirect error), keep public routes usable.
    // Otherwise users can get stuck in a redirect loop where /register never renders.
    if (error && !isAuthenticated && location.pathname !== '/register') {
      navigate('/', {
        state: {},
        replace: true,
      })
    }
  }, [error, isAuthenticated, navigate, location.pathname])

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
              <RbacInitializer>
                <MainLayout>
                  <PermissionRoute>
                    <Routes>
                      <Route path="/dashboard" element={<DashboardPage />} />
                      <Route path="/services" element={<ServicesListPage />} />
                      <Route path="/services/:serviceId" element={<ServiceDetailPage />} />
                      <Route path="/services/:serviceId/parser" element={<ParserEditorPage />} />
                      <Route path="/services/:serviceId/parser/history" element={<ParserHistoryPage />} />
                      <Route path="/logs" element={<LogsPage />} />
                      <Route path="/logs/:serviceId" element={<LogsPage />} />
                      <Route path="/selective-retrieval" element={<SelectiveRetrievalPage />} />
                      <Route path="/alerts" element={<AlertRulesPage />} />
                      <Route path="/alerts/new" element={<AlertRuleFormPage />} />
                      <Route path="/alerts/:id" element={<AlertRuleDetailPage />} />
                      <Route path="/alerts/:id/edit" element={<AlertRuleFormPage />} />
                      <Route path="/settings" element={<SettingsLayout />}>
                        <Route index element={<Navigate to="general" replace />} />
                        <Route path="general" element={<GeneralSettingsPage />} />
                        <Route path="team" element={<TeamPage />} />
                        <Route path="roles" element={<RolesPage />} />
                        <Route path="roles/new" element={<RoleEditorPage />} />
                        <Route path="roles/:roleId/edit" element={<RoleEditorPage />} />
                        <Route path="profile" element={<ProfilePage />} />
                      </Route>
                      <Route path="/forbidden" element={<ForbiddenPage />} />
                      <Route path="*" element={<Navigate to="/dashboard" replace />} />
                    </Routes>
                  </PermissionRoute>
                </MainLayout>
              </RbacInitializer>
            </AuthGuard>
          }
        />
      </Routes>
    </>
  )
}

export default App
