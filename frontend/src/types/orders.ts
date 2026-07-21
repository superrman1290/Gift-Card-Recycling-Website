export type OrderStatus =
  | 'DRAFT'
  | 'QUOTED'
  | 'SUBMITTED'
  | 'RISK_REVIEWING'
  | 'VERIFYING'
  | 'VERIFIED'
  | 'SETTLING'
  | 'PAID'
  | 'INVENTORIED'
  | 'COMPLETED'
  | 'VERIFY_FAILED'
  | 'REJECTED'
  | 'FROZEN'
  | 'APPEALING'
  | 'PAYMENT_FAILED'
  | 'CLOSED'
  | 'REFUNDED'

export type OrderSourceType =
  | 'PERSONAL_PURCHASE'
  | 'EMPLOYEE_BENEFIT'
  | 'GIFT'
  | 'ENTERPRISE_INVENTORY'
  | 'OTHER'

export interface OrderListItem {
  id: number
  orderNo: string
  userId: number
  quoteId: number
  cardProductId: number
  cardProductCode: string
  cardProductName: string
  imageUrl?: string | null
  faceValue: number
  quantity: number
  totalFaceValue: number
  recoveryRate: number
  estimatedAmount: number
  sourceType: OrderSourceType
  status: OrderStatus
  submittedAt: string
}

export interface OrderCard {
  id: number
  cardNoMasked: string
  cardPasswordMasked: string
  faceValue: number
  status: string
  verificationTaskStatus: string
  createdAt: string
}

export interface OrderStatusHistory {
  id: number
  oldStatus?: OrderStatus | null
  newStatus: OrderStatus
  operationType: string
  operatorType: string
  operatorId?: number | null
  remark?: string | null
  requestId: string
  createdAt: string
}

export interface OrderDetail extends OrderListItem {
  paymentAccountId: number
  paymentAccountType?: string | null
  paymentAccountMasked?: string | null
  sourceDescription?: string | null
  cards: OrderCard[]
  statusHistory: OrderStatusHistory[]
}

export interface CardSubmissionPayload {
  cardNo: string
  cardPassword: string
  faceValue: number
}

export interface CreateOrderPayload {
  quoteId: number
  cardProductId: number
  cards: CardSubmissionPayload[]
  paymentAccountId: number
  sourceType: OrderSourceType
  sourceDescription?: string
  idempotencyKey: string
}

export interface OrderQuery {
  status?: OrderStatus
  productId?: number
  userId?: number
  page?: number
  pageSize?: number
}
