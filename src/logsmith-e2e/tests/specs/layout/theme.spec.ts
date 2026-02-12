import { test, expect } from '../../fixtures/base.fixture'

test.describe('Theme Toggle', () => {
  test('theme toggle switches between modes', async ({ dashboardPage, page }) => {
    await dashboardPage.navigate()

    const themeButton = page.locator('header').getByRole('button', { name: 'Toggle theme' })
    await expect(themeButton).toBeVisible()

    await themeButton.click()

    const darkOption = page.getByRole('menuitem', { name: /dark/i })
    await darkOption.click()

    const isDark = await page.evaluate(() =>
      document.documentElement.classList.contains('dark')
    )
    expect(isDark).toBe(true)

    await themeButton.click()

    const lightOption = page.getByRole('menuitem', { name: /light/i })
    await lightOption.click()

    const isLight = await page.evaluate(() =>
      !document.documentElement.classList.contains('dark')
    )
    expect(isLight).toBe(true)
  })
})
