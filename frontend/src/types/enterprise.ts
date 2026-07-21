export type EnterpriseStatus = 'PENDING' | 'APPROVED' | 'REJECTED'
export type EnterpriseMemberRole = 'ENTERPRISE_ADMIN' | 'ENTERPRISE_MEMBER'

export interface EnterpriseProfile {
  id: number
  enterpriseNo: string
  name: string
  unifiedSocialCreditCode: string
  contactName: string
  contactMobile: string
  status: EnterpriseStatus
  rejectReason: string | null
  submittedAt: string
  reviewedAt: string | null
  memberRole: EnterpriseMemberRole | null
}

export interface EnterpriseOverview {
  profile: EnterpriseProfile
  memberCount: number
  batchCount: number
  apiKeyCount: number
  pendingSettlementAmount: number
}

export interface EnterpriseMember {
  id: number
  userId: number
  mobile: string
  nickname: string
  roleCode: EnterpriseMemberRole
  status: 'ACTIVE' | 'DISABLED'
  createdAt: string
}

export interface EnterpriseBatchItem {
  id: number
  rowNo: number
  productCode: string
  cardNoMasked: string | null
  faceValue: number
  recoveryRate: number | null
  estimatedAmount: number | null
  status: 'ACCEPTED' | 'FAILED'
  failureReason: string | null
}

export interface EnterpriseBatch {
  id: number
  enterpriseId: number
  batchNo: string
  idempotencyKey: string
  sourceType: 'JSON' | 'CSV' | 'EXCEL' | 'API'
  status: 'PROCESSING' | 'SUCCEEDED' | 'PARTIAL_SUCCESS' | 'FAILED'
  totalCount: number
  successCount: number
  failedCount: number
  totalFaceValue: number
  estimatedAmount: number
  submittedAt: string
  items: EnterpriseBatchItem[]
}

export interface EnterpriseApiKey {
  id: number
  name: string
  appKey: string
  secretMasked: string
  status: 'ACTIVE' | 'REVOKED'
  lastUsedAt: string | null
  createdAt: string
}

export interface EnterpriseIpItem {
  id: number
  ipAddress: string
  remark: string | null
  createdAt: string
}

export interface EnterpriseApiLog {
  id: number
  appKey: string
  requestMethod: string
  requestPath: string
  requestIp: string
  requestId: string
  responseStatus: number
  resultCode: string
  durationMs: number
  createdAt: string
}

export interface EnterpriseSettlement {
  id: number
  batchId: number
  batchNo: string
  settlementNo: string
  amount: number
  status: string
  createdAt: string
}

export interface EnterpriseQuoteItem {
  cardProductCode: string
  faceValue: number
  quantity: number
  recoveryRate: number | null
  estimatedAmount: number | null
  failureReason: string | null
}

export interface EnterpriseQuote {
  totalQuantity: number
  totalFaceValue: number
  estimatedAmount: number
  items: EnterpriseQuoteItem[]
}
