import type { Page, Locator } from '@playwright/test'
import { BasePage } from './base.page'

export class RegisterPage extends BasePage {
  readonly emailInput: Locator
  readonly passwordInput: Locator
  readonly confirmPasswordInput: Locator
  readonly firstNameInput: Locator
  readonly lastNameInput: Locator
  readonly orgNameInput: Locator
  readonly submitButton: Locator
  readonly signInLink: Locator

  constructor(page: Page) {
    super(page)
    this.emailInput = page.getByLabel('Email')
    this.passwordInput = page.getByLabel('Password', { exact: true })
    this.confirmPasswordInput = page.getByLabel('Confirm Password')
    this.firstNameInput = page.getByLabel('First Name')
    this.lastNameInput = page.getByLabel('Last Name')
    this.orgNameInput = page.getByLabel('Organization Name')
    this.submitButton = page.getByRole('button', { name: /create account/i })
    this.signInLink = page.getByRole('link', { name: /sign in/i })
  }

  get url(): string {
    return '/register'
  }

  async isReady(): Promise<boolean> {
    return this.submitButton.isVisible()
  }

  async fillForm(data: {
    email: string
    password: string
    confirmPassword: string
    firstName: string
    lastName: string
    orgName: string
  }) {
    await this.emailInput.fill(data.email)
    await this.passwordInput.fill(data.password)
    await this.confirmPasswordInput.fill(data.confirmPassword)
    await this.firstNameInput.fill(data.firstName)
    await this.lastNameInput.fill(data.lastName)
    await this.orgNameInput.fill(data.orgName)
  }
}
