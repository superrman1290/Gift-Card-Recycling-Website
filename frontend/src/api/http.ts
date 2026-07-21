import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios'

import { clearSession, readSession, writeSession } from '@/api/session'
import type { ApiResponse } from '@/types/api'
import type { TokenPair } from '@/types/auth'

interface RetriableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean
}

export const http = axios.create({
  baseURL: '/api/v1',
  timeout: 10_000,
  headers: {
    'Content-Type': 'application/json',
  },
})

let refreshPromise: Promise<TokenPair> | null = null

http.interceptors.request.use((config) => {
  const session = readSession()
  if (session) config.headers.Authorization = `${session.tokenType} ${session.accessToken}`
  return config
})

http.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiResponse<unknown>>) => {
    const config = error.config as RetriableRequestConfig | undefined
    const session = readSession()
    const isAuthRequest = config?.url?.startsWith('/auth/') ?? false
    if (error.response?.status !== 401 || !config || config._retry || !session || isAuthRequest) {
      return Promise.reject(error)
    }

    config._retry = true
    try {
      refreshPromise ??= axios
        .post<ApiResponse<TokenPair>>('/api/v1/auth/refresh', {
          refreshToken: session.refreshToken,
        })
        .then((response) => response.data.data)
        .finally(() => {
          refreshPromise = null
        })
      const tokens = await refreshPromise
      writeSession(tokens)
      config.headers.Authorization = `${tokens.tokenType} ${tokens.accessToken}`
      return http(config)
    } catch (refreshError) {
      clearSession()
      return Promise.reject(refreshError)
    }
  },
)

export function apiErrorMessage(error: unknown, fallback = '操作失败，请稍后重试'): string {
  if (axios.isAxiosError<ApiResponse<unknown>>(error)) {
    return error.response?.data?.message || fallback
  }
  return fallback
}

export async function publicPing(): Promise<ApiResponse<{ status: string }>> {
  const response = await http.get<ApiResponse<{ status: string }>>('/public/ping')
  return response.data
}
