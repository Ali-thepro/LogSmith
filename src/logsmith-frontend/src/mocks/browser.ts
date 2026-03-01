import { setupWorker } from 'msw/browser'
import { serviceHandlers } from './service-handlers'

export const worker = setupWorker(...serviceHandlers)
