import { test, expect } from '../../fixtures/base.fixture'

test.use({ storageState: { cookies: [], origins: [] } })

test.describe('Register Page', () => {
  test('form loads with all fields', async ({ registerPage }) => {
    await registerPage.navigate()

    await expect(registerPage.emailInput).toBeVisible()
    await expect(registerPage.passwordInput).toBeVisible()
    await expect(registerPage.confirmPasswordInput).toBeVisible()
    await expect(registerPage.firstNameInput).toBeVisible()
    await expect(registerPage.lastNameInput).toBeVisible()
    await expect(registerPage.orgNameInput).toBeVisible()
    await expect(registerPage.submitButton).toBeVisible()
  })

  test('has link back to sign in', async ({ registerPage }) => {
    await registerPage.navigate()

    await expect(registerPage.signInLink).toBeVisible()
  })
})
