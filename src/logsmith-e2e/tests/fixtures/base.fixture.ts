import { test as base } from '@playwright/test'
import { HomePage } from '../pages/home.page'
import { LoginPage } from '../pages/login.page'
import { RegisterPage } from '../pages/register.page'
import { DashboardPage } from '../pages/dashboard.page'
import { KeycloakLoginPage } from '../pages/keycloak-login.page'
import { GeneralSettingsPage } from '../pages/settings/general.page'
import { TeamSettingsPage } from '../pages/settings/team.page'
import { ProfileSettingsPage } from '../pages/settings/profile.page'

interface Fixtures {
  homePage: HomePage
  loginPage: LoginPage
  registerPage: RegisterPage
  dashboardPage: DashboardPage
  keycloakLoginPage: KeycloakLoginPage
  generalSettingsPage: GeneralSettingsPage
  teamSettingsPage: TeamSettingsPage
  profileSettingsPage: ProfileSettingsPage
}

export const test = base.extend<Fixtures>({
  homePage: async ({ page }, use) => {
    await use(new HomePage(page))
  },
  loginPage: async ({ page }, use) => {
    await use(new LoginPage(page))
  },
  registerPage: async ({ page }, use) => {
    await use(new RegisterPage(page))
  },
  dashboardPage: async ({ page }, use) => {
    await use(new DashboardPage(page))
  },
  keycloakLoginPage: async ({ page }, use) => {
    await use(new KeycloakLoginPage(page))
  },
  generalSettingsPage: async ({ page }, use) => {
    await use(new GeneralSettingsPage(page))
  },
  teamSettingsPage: async ({ page }, use) => {
    await use(new TeamSettingsPage(page))
  },
  profileSettingsPage: async ({ page }, use) => {
    await use(new ProfileSettingsPage(page))
  },
})

export { expect } from '@playwright/test'
