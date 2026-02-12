import { test, expect } from '../../fixtures/base.fixture'

test.describe('Logout Flow', () => {
  test('sign out redirects away from dashboard', async ({ dashboardPage, page }) => {
    await dashboardPage.navigate()
    await expect(dashboardPage.welcomeHeading).toBeVisible()

    // Sign out button is in the main header area
    await page.getByRole('button', { name: /sign out/i }).click()

    // After sign out, user should no longer be on the dashboard
    await expect(dashboardPage.welcomeHeading).not.toBeVisible({ timeout: 15000 })
  })
})
