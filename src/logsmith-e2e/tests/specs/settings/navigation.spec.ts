import { test, expect } from '../../fixtures/base.fixture'

test.describe('Settings Navigation', () => {
  test('navigates to general settings and loads content', async ({ generalSettingsPage, page }) => {
    await generalSettingsPage.navigate()

    await expect(page).toHaveURL(/.*\/settings\/general/)
    await expect(page.getByText('General Settings')).toBeVisible({ timeout: 10000 })
  })

  test('navigates to team settings and loads content', async ({ teamSettingsPage, page }) => {
    await teamSettingsPage.navigate()

    await expect(page).toHaveURL(/.*\/settings\/team/)
    await expect(page.getByText('Team Management')).toBeVisible({ timeout: 10000 })
  })

  test('navigates to profile settings and loads content', async ({ profileSettingsPage, page }) => {
    await profileSettingsPage.navigate()

    await expect(page).toHaveURL(/.*\/settings\/profile/)
    await expect(page.getByText('Profile').first()).toBeVisible({ timeout: 10000 })
  })

  test('settings are accessible from sidebar', async ({ dashboardPage, page }) => {
    await dashboardPage.navigate()

    await expect(page.getByRole('button', { name: 'Settings' })).toBeVisible()
    await page.getByRole('button', { name: 'Settings' }).click()

    await page.getByRole('link', { name: 'General' }).click()

    await expect(page).toHaveURL(/.*\/settings\/general/)
  })

  test('can navigate between settings tabs via sidebar', async ({ generalSettingsPage, page }) => {
    await generalSettingsPage.navigate()

    await page.getByRole('link', { name: 'Team' }).click()
    await expect(page).toHaveURL(/.*\/settings\/team/)

    await page.getByRole('link', { name: 'Profile' }).click()
    await expect(page).toHaveURL(/.*\/settings\/profile/)

    await page.getByRole('link', { name: 'General' }).click()
    await expect(page).toHaveURL(/.*\/settings\/general/)
  })
})
