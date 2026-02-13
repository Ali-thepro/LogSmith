import type { Page } from '@playwright/test'
import { expect } from '@playwright/test'
import { KeycloakLoginPage } from '../pages/keycloak-login.page'
import { TestData } from '../fixtures/test-data'

export async function authenticateViaUI(
  page: Page,
  credentials = TestData.users.standard
): Promise<void> {
  await page.goto('/')
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible()

  await page.getByRole('button', { name: /log in/i }).first().click()
  await page.waitForTimeout(3000)

  const keycloakLogin = new KeycloakLoginPage(page)
  await keycloakLogin.loginButton.waitFor({ state: 'visible', timeout: 15000 })
  await keycloakLogin.login(credentials.username, credentials.password)

  await page.waitForURL('**/dashboard', { timeout: 30000 })

  await expect(page.getByRole('heading', { name: /welcome/i })).toBeVisible({
    timeout: 15000,
  })
}
