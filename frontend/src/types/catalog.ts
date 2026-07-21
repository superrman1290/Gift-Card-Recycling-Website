export interface CardCategory {
  id: number
  code: string
  name: string
  description?: string | null
  sortOrder: number
  enabled: boolean
  productCount: number
}

export interface CardDenomination {
  id: number
  productId: number
  faceValue: number
  sortOrder: number
  enabled: boolean
  recoveryRateId?: number | null
  recoveryRate?: number | null
  recoveryRateEnabled: boolean
}

export interface CardProduct {
  id: number
  categoryId: number
  categoryName: string
  code: string
  name: string
  issuer: string
  description?: string | null
  imageUrl?: string | null
  redemptionInstructions?: string | null
  sortOrder: number
  enabled: boolean
  denominations: CardDenomination[]
}

export interface RecoveryRate {
  id: number
  productId: number
  productName: string
  denominationId: number
  faceValue: number
  recoveryRate: number
  enabled: boolean
  updatedAt: string
}

export interface RecoveryRateHistory {
  id: number
  recoveryRateId: number
  productId: number
  productName: string
  denominationId: number
  faceValue: number
  oldRate?: number | null
  newRate: number
  changedBy?: number | null
  changeReason: string
  createdAt: string
}

export interface CardQuote {
  quoteId: number
  quoteNo: string
  cardProductId: number
  cardProductCode: string
  cardProductName: string
  imageUrl?: string | null
  faceValue: number
  quantity: number
  recoveryRate: number
  estimatedAmount: number
  expiresAt: string
  valid: boolean
}

export interface CategoryPayload {
  code: string
  name: string
  description?: string
  sortOrder: number
  enabled: boolean
}

export interface ProductPayload {
  categoryId: number
  code: string
  name: string
  issuer: string
  description?: string
  imageUrl?: string
  redemptionInstructions?: string
  sortOrder: number
  enabled: boolean
}

export interface DenominationPayload {
  faceValue: number
  sortOrder: number
  enabled: boolean
}

export interface RecoveryRatePayload {
  recoveryRate: number
  enabled: boolean
  changeReason: string
}
