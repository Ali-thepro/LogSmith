import type { Page, Locator } from '@playwright/test'
import { BasePage } from '../base.page'

export class ProfileSettingsPage extends BasePage {
  readonly heading: Locator

  constructor(page: Page) {
    super(page)
    this.heading = page.getByRole('heading', { name: /profile/i })
  }

  get url(): string {
    return '/settings/profile'
  }

  async isReady(): Promise<boolean> {
    return this.heading.isVisible()
  }
}
