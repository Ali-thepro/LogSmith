import type { TAuthConfig, TRefreshTokenExpiredEvent } from 'react-oauth2-code-pkce'

const keycloakBaseUrl = import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180'

export const authConfig: TAuthConfig = {
  clientId: 'logsmith-frontend',
  authorizationEndpoint:
    `${keycloakBaseUrl}/realms/logsmith/protocol/openid-connect/auth`,
  tokenEndpoint:
    `${keycloakBaseUrl}/realms/logsmith/protocol/openid-connect/token`,
  logoutEndpoint:
    `${keycloakBaseUrl}/realms/logsmith/protocol/openid-connect/logout`,
  redirectUri: typeof window !== 'undefined' ? `${window.location.origin}/dashboard` : '',
  scope: 'openid profile email roles organization:*',

  storage: 'local',
  decodeToken: true,
  autoLogin: false,

  refreshTokenExpiryStrategy: 'renewable',
  onRefreshTokenExpire: (event: TRefreshTokenExpiredEvent) => {
    event.logIn(undefined, undefined, 'redirect')
  },


}
