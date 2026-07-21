export type UserRole =
  | 'USER'
  | 'ENTERPRISE_ADMIN'
  | 'ENTERPRISE_MEMBER'
  | 'PLATFORM_ADMIN'
  | 'RISK_AUDITOR'
  | 'FINANCE_ADMIN'
  | 'CUSTOMER_SERVICE'

export interface AuthUser {
  id: number
  mobile: string
  nickname: string
  roles: UserRole[]
}

export interface TokenPair {
  tokenType: 'Bearer'
  accessToken: string
  expiresInSeconds: number
  refreshToken: string
  refreshTokenExpiresAt: string
  user: AuthUser
}

export interface AuthSession extends TokenPair {
  storedAt: number
}

export interface UserProfile {
  id: number
  mobile: string
  nickname: string
  status: string
  roles: UserRole[]
  identityStatus: IdentityStatus
  paymentAccountCount: number
}

export type IdentityStatus = 'NOT_SUBMITTED' | 'PENDING' | 'APPROVED' | 'REJECTED'

export interface IdentityVerification {
  id: number | null
  userId: number
  mobile: string | null
  realName: string | null
  idCardNo: string | null
  status: IdentityStatus
  rejectReason: string | null
  submittedAt: string | null
  reviewedAt: string | null
}

export type PaymentAccountType = 'BANK_CARD' | 'ALIPAY' | 'WECHAT'

export interface PaymentAccount {
  id: number
  accountType: PaymentAccountType
  accountName: string
  accountNo: string
  defaultAccount: boolean
  createdAt: string
}
