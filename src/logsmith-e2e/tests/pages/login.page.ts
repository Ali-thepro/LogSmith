import type { Page, Locator } from '@playwright/test'
import { BasePage } from './base.page'

export class LoginPage extends BasePage {
  readonly redirectingText: Locator
  readonly registerLink: Locator

  constructor(page: Page) {
    super(page)
    this.redirectingText = page.getByText(/redirecting to sign in/i)
    this.registerLink = page.getByRole('link', { name: /create one/i })
  }

  get url(): string {
    return '/login'
  }

  async isReady(): Promise<boolean> {
    return this.redirectingText.isVisible()
  }
}
