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
}
