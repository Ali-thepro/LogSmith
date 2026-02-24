import type { Page, Locator } from '@playwright/test'

export abstract class BasePage {
  readonly page: Page
  readonly themeToggle: Locator

  constructor(page: Page) {
    this.page = page
    this.themeToggle = page.locator('header').getByRole('button', { name: 'Toggle theme' })
  }

  abstract get url(): string

  async navigate() {
    await this.page.goto(this.url)
  }
}
