import { test as setup, expect } from '@playwright/test'
import { authenticateViaUI } from './helpers/auth.helper'

const authFile = 'tests/.auth/user.json'

setup('authenticate as standard user', async ({ page }) => {
  await authenticateViaUI(page)

  await expect(page.getByRole('heading', { name: /welcome/i })).toBeVisible()

  // Wait for redux-persist to save the tenant state to localStorage.
  await page.waitForFunction(() => {
    const raw = localStorage.getItem('persist:logsmith')
    if (!raw) return false
    const state = JSON.parse(raw)
    const tenant = JSON.parse(state.tenant)
    return tenant.currentTenant !== null
  }, { timeout: 30000 })

  await page.context().storageState({ path: authFile })
})
