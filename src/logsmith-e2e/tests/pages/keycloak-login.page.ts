import type { Page, Locator } from '@playwright/test'

export class KeycloakLoginPage {
  readonly page: Page
  readonly usernameInput: Locator
  readonly passwordInput: Locator
  readonly loginButton: Locator
  readonly errorMessage: Locator

  constructor(page: Page) {
    this.page = page
    this.usernameInput = page.locator('#username')
    this.passwordInput = page.locator('#password')
    this.loginButton = page.locator('#kc-login')
    this.errorMessage = page.locator('#input-error-password')
  }

  async login(username: string, password: string) {
    await this.usernameInput.fill(username)
    await this.loginButton.click()
    await this.passwordInput.fill(password)
    await this.loginButton.click()
  }

  async isReady(): Promise<boolean> {
    return this.loginButton.isVisible()
  }
}
