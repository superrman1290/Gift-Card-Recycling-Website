export type RiskLevel = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
export type RiskReviewStatus = 'AUTO_APPROVED' | 'PENDING' | 'APPROVED' | 'REJECTED' | 'FROZEN'
export type RiskDecision = 'APPROVED' | 'REJECTED' | 'FROZEN'
export type AppealDecision = 'APPROVED' | 'REJECTED' | 'CLOSED'

export interface RiskRuleHit {
  id: number
  ruleCode: string
  riskLevel: RiskLevel
  evidence: string
  createdAt: string
}

export interface RiskReview {
  id: number
  orderId: number
  orderNo: string
  cardProductName?: string | null
  estimatedAmount: number
  riskLevel: RiskLevel
  status: RiskReviewStatus
  decision?: RiskDecision | null
  score: number
  reviewerId?: number | null
  remark?: string | null
  createdAt: string
  reviewedAt?: string | null
  hits: RiskRuleHit[]
}

export interface Appeal {
  id: number
  orderId: number
  userId: number
  reason: string
  status: 'PENDING' | 'RESOLVED'
  reviewerId?: number | null
  reviewedAt?: string | null
  result?: AppealDecision | null
  remark?: string | null
  createdAt: string
}

export interface VerificationTask {
  id: number
  taskNo: string
  messageId: string
  orderId: number
  orderNo?: string | null
  orderCardId: number
  cardNoMasked?: string | null
  status: string
  publishAttempts: number
  consumeAttempts: number
  lastResultCode?: string | null
  lastError?: string | null
  nextRetryAt?: string | null
  deadLetteredAt?: string | null
  createdAt: string
  updatedAt: string
}
