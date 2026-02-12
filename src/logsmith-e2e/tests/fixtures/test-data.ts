export const TestData = {
  users: {
    standard: {
      username: process.env.TEST_USER_EMAIL ?? 'user@logsmith.com',
      password: process.env.TEST_USER_PASSWORD ?? 'user',
    },
    admin: {
      username: process.env.TEST_ADMIN_EMAIL ?? 'admin@logsmith.com',
      password: process.env.TEST_ADMIN_PASSWORD ?? 'admin',
    },
  },
  urls: {
    keycloak: process.env.KEYCLOAK_URL ?? 'http://localhost:8180',
  },
} as const
