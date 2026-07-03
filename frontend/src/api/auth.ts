import http from './http'

export interface RegisterRequest {
  username: string
  email: string
  password: string
  displayName?: string
}

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  accessToken: string
  refreshToken: string
  userId: number
  username: string
  displayName: string
  email: string
  avatarUrl?: string
}

export const register = (data: RegisterRequest): Promise<LoginResponse> => {
  return http.post('/auth/register', data)
}

export const login = (data: LoginRequest): Promise<LoginResponse> => {
  return http.post('/auth/login', data)
}

export const refreshToken = (refreshToken: string): Promise<LoginResponse> => {
  return http.post('/auth/refresh', null, {
    headers: {
      'Refresh-Token': refreshToken
    }
  })
}
