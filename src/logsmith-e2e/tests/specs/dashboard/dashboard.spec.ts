import { test, expect } from '../../fixtures/base.fixture'

test.describe('Dashboard', () => {
  test('loads with welcome message', async ({ dashboardPage }) => {
    await dashboardPage.navigate()

    await expect(dashboardPage.welcomeHeading).toBeVisible({ timeout: 10000 })
  })

  test('displays stat cards', async ({ dashboardPage }) => {
    await dashboardPage.navigate()

    // Web assertions auto-wait: Playwright retries until element is visible or timeout
    await expect(dashboardPage.membersCard).toBeVisible({ timeout: 10000 })
    await expect(dashboardPage.page.locator('[data-slot="card-title"]').filter({ hasText: 'Pending Invitations' })).toBeVisible()
    await expect(dashboardPage.page.locator('[data-slot="card-title"]').filter({ hasText: 'Domains' })).toBeVisible()
    await expect(dashboardPage.page.locator('[data-slot="card-title"]').filter({ hasText: 'Status' })).toBeVisible()
  })

  test('shows getting started section', async ({ dashboardPage }) => {
    await dashboardPage.navigate()

    await expect(dashboardPage.gettingStarted).toBeVisible({ timeout: 10000 })
  })
})
