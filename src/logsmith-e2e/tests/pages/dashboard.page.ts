import type { Page, Locator } from '@playwright/test'
import { BasePage } from './base.page'

export class DashboardPage extends BasePage {
  readonly welcomeHeading: Locator
  readonly sidebar: Locator
  readonly sidebarTrigger: Locator

  constructor(page: Page) {
    super(page)
    this.welcomeHeading = page.getByRole('heading', { name: /welcome/i })
    this.sidebar = page.locator('[data-slot="sidebar"]')
    this.sidebarTrigger = page.getByRole('button', { name: /toggle sidebar/i })
  }

  get url(): string {
    return '/dashboard'
  }

  async isReady(): Promise<boolean> {
    return this.welcomeHeading.isVisible()
  }
}
