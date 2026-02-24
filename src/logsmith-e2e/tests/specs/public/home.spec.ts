import { test, expect } from '../../fixtures/base.fixture'

test.use({ storageState: { cookies: [], origins: [] } })

test.describe('Public Homepage', () => {
  test('renders branding and hero content', async ({ homePage }) => {
    await homePage.navigate()

    await expect(homePage.branding).toBeVisible()
    await expect(homePage.heroHeading).toBeVisible()
    await expect(homePage.heroHeading).toContainText('Log ingestion, simplified')
  })

  test('shows Login and Sign Up for unauthenticated users', async ({ homePage }) => {
    await homePage.navigate()

    await expect(homePage.loginButton).toBeVisible()
    await expect(homePage.signUpLink).toBeVisible()
  })

  test('Login button redirects to Keycloak', async ({ homePage, page }) => {
    await homePage.navigate()
    await homePage.loginButton.click()

    await page.waitForURL(/.*8180.*|.*keycloak.*/, { timeout: 15000 })
  })

  test('Sign Up navigates to /register', async ({ homePage, page }) => {
    await homePage.navigate()
    await homePage.signUpLink.click()

    await expect(page).toHaveURL(/.*\/register/)
  })

  test('Get Started navigates to /register', async ({ homePage, page }) => {
    await homePage.navigate()
    await homePage.getStartedLink.click()

    await expect(page).toHaveURL(/.*\/register/)
  })

  test('theme toggle is present', async ({ homePage }) => {
    await homePage.navigate()

    await expect(homePage.themeToggle).toBeVisible()
  })
})
