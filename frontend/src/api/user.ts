import { http } from '@/api/http'
import type { ApiResponse } from '@/types/api'
import type {
  IdentityStatus,
  IdentityVerification,
  PaymentAccount,
  PaymentAccountType,
  UserProfile,
} from '@/types/auth'

export async function getProfile(): Promise<UserProfile> {
  const response = await http.get<ApiResponse<UserProfile>>('/users/me')
  return response.data.data
}

export async function getIdentity(): Promise<IdentityVerification> {
  const response = await http.get<ApiResponse<IdentityVerification>>('/users/me/identity')
  return response.data.data
}

export async function submitIdentity(payload: {
  realName: string
  idCardNo: string
  idCardFrontFileId?: number
  idCardBackFileId?: number
}): Promise<IdentityVerification> {
  const response = await http.post<ApiResponse<IdentityVerification>>('/users/me/identity', payload)
  return response.data.data
}

export async function listPaymentAccounts(): Promise<PaymentAccount[]> {
  const response = await http.get<ApiResponse<PaymentAccount[]>>('/users/me/payment-accounts')
  return response.data.data
}

export async function createPaymentAccount(payload: {
  accountType: PaymentAccountType
  accountName: string
  accountNo: string
}): Promise<PaymentAccount> {
  const response = await http.post<ApiResponse<PaymentAccount>>('/users/me/payment-accounts', payload)
  return response.data.data
}

export async function setDefaultPaymentAccount(accountId: number): Promise<PaymentAccount> {
  const response = await http.patch<ApiResponse<PaymentAccount>>(
    `/users/me/payment-accounts/${accountId}/default`,
  )
  return response.data.data
}

export async function deletePaymentAccount(accountId: number): Promise<void> {
  await http.delete(`/users/me/payment-accounts/${accountId}`)
}

export async function listIdentityReviews(status: IdentityStatus): Promise<IdentityVerification[]> {
  const response = await http.get<ApiResponse<IdentityVerification[]>>(
    '/admin/identity-verifications',
    { params: { status } },
  )
  return response.data.data
}

export async function reviewIdentity(
  verificationId: number,
  result: 'APPROVED' | 'REJECTED',
  remark?: string,
): Promise<IdentityVerification> {
  const response = await http.patch<ApiResponse<IdentityVerification>>(
    `/admin/identity-verifications/${verificationId}`,
    { result, remark },
  )
  return response.data.data
}
