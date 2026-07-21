import { http } from '@/api/http'
import type { ApiResponse } from '@/types/api'
import type { TokenPair } from '@/types/auth'

export interface RegisterPayload {
  mobile: string
  smsCode: string
  password: string
  nickname?: string
}

export interface EnterpriseRegisterPayload extends RegisterPayload {
  enterpriseName: string
  unifiedSocialCreditCode: string
  contactName: string
}

export interface LoginPayload {
  mobile: string
  password: string
}

export async function sendRegistrationCode(mobile: string): Promise<number> {
  const response = await http.post<ApiResponse<{ expiresInSeconds: number }>>('/auth/sms/register', {
    mobile,
  })
  return response.data.data.expiresInSeconds
}

export async function register(payload: RegisterPayload): Promise<TokenPair> {
  const response = await http.post<ApiResponse<TokenPair>>('/auth/register', payload)
  return response.data.data
}

export async function registerEnterprise(payload: EnterpriseRegisterPayload): Promise<TokenPair> {
  const response = await http.post<ApiResponse<TokenPair>>('/auth/enterprise/register', payload)
  return response.data.data
}

export async function login(payload: LoginPayload): Promise<TokenPair> {
  const response = await http.post<ApiResponse<TokenPair>>('/auth/login', payload)
  return response.data.data
}

export async function logout(refreshToken: string): Promise<void> {
  await http.post('/auth/logout', { refreshToken })
}
