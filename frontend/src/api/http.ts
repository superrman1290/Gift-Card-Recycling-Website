import axios from 'axios'

import type { ApiResponse } from '@/types/api'

export const http = axios.create({
  baseURL: '/api/v1',
  timeout: 10_000,
  headers: {
    'Content-Type': 'application/json',
  },
})

http.interceptors.response.use((response) => response, (error: unknown) => Promise.reject(error))

export async function publicPing(): Promise<ApiResponse<{ status: string }>> {
  const response = await http.get<ApiResponse<{ status: string }>>('/public/ping')
  return response.data
}

