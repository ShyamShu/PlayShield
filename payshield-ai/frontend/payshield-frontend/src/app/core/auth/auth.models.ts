
export type RoleName = 'ADMIN' | 'ANALYST' | 'AUDITOR';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  displayName: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: 'Bearer';
  expiresIn: number;
}

export interface JwtClaims {
  sub: string;
  email: string;
  roles: RoleName[];
  iss: string;
  aud: string | string[];
  iat: number;
  exp: number;
  jti: string;
}

export interface AuthenticatedUser {
  id: string;
  email: string;
  roles: RoleName[];
}
