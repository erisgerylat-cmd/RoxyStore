import http from './http'

export interface HealthResponse {
  status: string
  service: string
  version: string
  timestamp: number
}

export const checkHealth = (): Promise<HealthResponse> => {
  return http.get('/health')
}
