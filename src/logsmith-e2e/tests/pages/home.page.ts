import type { Page, Locator } from '@playwright/test'
import { BasePage } from './base.page'

export class HomePage extends BasePage {
  readonly loginButton: Locator
  readonly signUpLink: Locator
  readonly heroHeading: Locator
  readonly dashboardLink: Locator
  readonly getStartedLink: Locator
  readonly branding: Locator

  constructor(page: Page) {
    super(page)
    this.loginButton = page.getByRole('button', { name: /log in/i }).first()
    this.signUpLink = page.getByRole('link', { name: /sign up/i }).first()
    this.heroHeading = page.getByRole('heading', { level: 1 })
    this.dashboardLink = page.getByRole('link', { name: /go to dashboard/i }).first()
    this.getStartedLink = page.getByRole('link', { name: /get started/i })
    this.branding = page.getByText('LogSmith').first()
  }

  get url(): string {
    return '/'
  }

  async isReady(): Promise<boolean> {
    return this.heroHeading.isVisible()
  }
}
