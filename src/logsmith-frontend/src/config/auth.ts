import type { TAuthConfig, TRefreshTokenExpiredEvent } from 'react-oauth2-code-pkce'

export const authConfig: TAuthConfig = {
  clientId: 'logsmith-frontend',
  authorizationEndpoint:
    'http://localhost:8180/realms/logsmith/protocol/openid-connect/auth',
  tokenEndpoint:
    'http://localhost:8180/realms/logsmith/protocol/openid-connect/token',
  logoutEndpoint:
    'http://localhost:8180/realms/logsmith/protocol/openid-connect/logout',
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
