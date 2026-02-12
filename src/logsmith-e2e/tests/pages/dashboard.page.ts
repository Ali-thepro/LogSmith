import type { Page, Locator } from '@playwright/test'
import { BasePage } from './base.page'

export class DashboardPage extends BasePage {
  readonly welcomeHeading: Locator
  readonly sidebar: Locator
  readonly sidebarTrigger: Locator
  readonly membersCard: Locator
  readonly gettingStarted: Locator

  constructor(page: Page) {
    super(page)
    this.welcomeHeading = page.getByRole('heading', { name: /welcome/i })
    this.sidebar = page.locator('[data-slot="sidebar"]')
    this.sidebarTrigger = page.getByRole('button', { name: /toggle sidebar/i })
    this.membersCard = page.locator('[data-slot="card-title"]').filter({ hasText: 'Members' })
    this.gettingStarted = page.getByText('Getting Started')
  }

  get url(): string {
    return '/dashboard'
  }
}
