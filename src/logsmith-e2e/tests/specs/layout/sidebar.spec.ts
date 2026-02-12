import { test, expect } from '../../fixtures/base.fixture'

test.describe('Sidebar', () => {
  test('sidebar is visible on dashboard', async ({ dashboardPage }) => {
    await dashboardPage.navigate()

    await expect(dashboardPage.sidebar).toBeVisible()
  })

  test('sidebar contains navigation links', async ({ dashboardPage, page }) => {
    await dashboardPage.navigate()

    await expect(page.getByRole('link', { name: 'Dashboard' })).toBeVisible()
    await expect(page.getByRole('button', { name: 'Settings' })).toBeVisible()
  })

  test('sidebar toggle collapses and expands with Ctrl+B', async ({ dashboardPage, page }) => {
    await dashboardPage.navigate()
    await expect(dashboardPage.sidebar).toBeVisible()

    // Collapse
    await page.keyboard.press('Control+b')
    // The sidebar data-state attribute changes to "collapsed"
    await expect(dashboardPage.sidebar).toHaveAttribute('data-state', 'collapsed')

    // Expand
    await page.keyboard.press('Control+b')
    await expect(dashboardPage.sidebar).toHaveAttribute('data-state', 'expanded')
  })
})
