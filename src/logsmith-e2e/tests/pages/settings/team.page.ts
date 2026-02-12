import type { Page, Locator } from '@playwright/test'
import { BasePage } from '../base.page'

export class TeamSettingsPage extends BasePage {
  readonly heading: Locator

  constructor(page: Page) {
    super(page)
    this.heading = page.getByText('Team Management')
  }

  get url(): string {
    return '/settings/team'
  }

  async isReady(): Promise<boolean> {
    return this.heading.isVisible()
  }
}
