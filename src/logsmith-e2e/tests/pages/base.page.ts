import type { Page, Locator } from '@playwright/test'

export abstract class BasePage {
  readonly page: Page
  readonly themeToggle: Locator

  constructor(page: Page) {
    this.page = page
    this.themeToggle = page.locator('header').getByRole('button', { name: 'Toggle theme' })
  }

  abstract get url(): string
  abstract isReady(): Promise<boolean>

  async navigate(path?: string) {
    await this.page.goto(path ?? this.url)
    await this.waitForPageLoad()
  }

  async waitForPageLoad() {
    await this.page.waitForLoadState('domcontentloaded')
  }

  async toggleTheme() {
    await this.themeToggle.click()
  }

  async isDarkMode(): Promise<boolean> {
    return this.page.evaluate(() =>
      document.documentElement.classList.contains('dark')
    )
  }
}
