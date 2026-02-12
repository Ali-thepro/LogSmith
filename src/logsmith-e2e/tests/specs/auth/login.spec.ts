import { test, expect } from '../../fixtures/base.fixture'
import { TestData } from '../../fixtures/test-data'

test.use({ storageState: { cookies: [], origins: [] } })

test.describe('Login Flow', () => {
  test('full login flow: homepage -> keycloak -> dashboard', async ({
    homePage,
    keycloakLoginPage,
    page,
  }) => {
    await homePage.navigate()
    await homePage.loginButton.click()

    await keycloakLoginPage.loginButton.waitFor({ state: 'visible' })
    await keycloakLoginPage.login(
      TestData.users.standard.username,
      TestData.users.standard.password
    )

    await page.waitForURL('**/dashboard', { timeout: 30000 })
    await expect(page.getByRole('heading', { name: /welcome/i })).toBeVisible()
  })

  test('invalid credentials show error on Keycloak page', async ({
    homePage,
    keycloakLoginPage,
  }) => {
    await homePage.navigate()
    await homePage.loginButton.click()

    await keycloakLoginPage.loginButton.waitFor({ state: 'visible' })
    await keycloakLoginPage.login('invalid@example.com', 'wrong-password')

    await expect(keycloakLoginPage.errorMessage).toBeVisible()
  })
})
