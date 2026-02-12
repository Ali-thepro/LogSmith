import type { Page, Locator } from '@playwright/test'
import { BasePage } from '../base.page'

export class GeneralSettingsPage extends BasePage {
  readonly heading: Locator
  readonly noOrgMessage: Locator

  constructor(page: Page) {
    super(page)
    this.heading = page.getByText('General Settings')
    this.noOrgMessage = page.getByText('No organization selected')
  }

  get url(): string {
    return '/settings/general'
  }

  async isReady(): Promise<boolean> {
    const hasHeading = await this.heading.isVisible().catch(() => false)
    const hasNoOrg = await this.noOrgMessage.isVisible().catch(() => false)
    return hasHeading || hasNoOrg
  }
}
