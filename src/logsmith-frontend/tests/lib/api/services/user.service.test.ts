import { describe, it, expect } from 'vitest'
import { userService } from '@/lib/api/services/user.service'
import { server } from '../../../mocks/server'
import { http, HttpResponse } from 'msw'
import { mockUser } from '../../../mocks/handlers'

describe('userService', () => {
  describe('getCurrentUser', () => {
    it('fetches the current user', async () => {
      const user = await userService.getCurrentUser()

      expect(user).toEqual(mockUser)
    })

    it('throws error when request fails', async () => {
      server.use(
        http.get('/api/users/me', () => {
          return new HttpResponse(null, { status: 500 })
        })
      )

      await expect(userService.getCurrentUser()).rejects.toThrow()
    })

    it('returns user with expected properties', async () => {
      const user = await userService.getCurrentUser()

      expect(user).toHaveProperty('id')
      expect(user).toHaveProperty('email')
      expect(user).toHaveProperty('displayName')
      expect(user).toHaveProperty('firstName')
      expect(user).toHaveProperty('lastName')
      expect(user).toHaveProperty('tenants')
      expect(user).toHaveProperty('isActive')
    })
  })
})
