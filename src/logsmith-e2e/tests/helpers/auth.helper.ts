import type { Page } from '@playwright/test'
import { expect } from '@playwright/test'
import { KeycloakLoginPage } from '../pages/keycloak-login.page'
import { TestData } from '../fixtures/test-data'

export async function authenticateViaUI(
  page: Page,
  credentials = TestData.users.standard
): Promise<void> {
  page.on('console', msg => console.log(`BROWSER [${msg.type()}]:`, msg.text()))
  page.on('pageerror', err => console.log('PAGE ERROR:', err.message))
  page.on('requestfailed', req => console.log('REQUEST FAILED:', req.url(), req.failure()?.errorText))
  await page.goto('/')
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible()

  console.log('DEBUG: Current URL before click:', page.url())

  await page.getByRole('button', { name: /log in/i }).first().click()
  await page.waitForTimeout(3000)
  console.log('DEBUG: Current URL after click:', page.url())

  const keycloakLogin = new KeycloakLoginPage(page)
  await keycloakLogin.loginButton.waitFor({ state: 'visible', timeout: 15000 })
  await keycloakLogin.login(credentials.username, credentials.password)

  await page.waitForURL('**/dashboard', { timeout: 30000 })

  await expect(page.getByRole('heading', { name: /welcome/i })).toBeVisible({
    timeout: 15000,
  })
}
