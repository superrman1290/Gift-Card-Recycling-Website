export type SettlementStatus = 'PENDING' | 'PROCESSING' | 'SUCCEEDED' | 'FAILED'
export type PaymentStatus = 'PROCESSING' | 'SUCCEEDED' | 'FAILED'
export type ReconciliationStatus = 'MATCHED' | 'MISMATCH'
export type InventoryStatus = 'PENDING' | 'AVAILABLE' | 'LOCKED' | 'SOLD' | 'INVALID' | 'EXPIRED'

export interface SettlementHistory {
  id: number
  oldStatus?: SettlementStatus | null
  newStatus: SettlementStatus
  operationType: string
  operatorType: string
  operatorId?: number | null
  remark?: string | null
  createdAt: string
}

export interface PaymentHistory {
  id: number
  oldStatus?: PaymentStatus | null
  newStatus: PaymentStatus
  providerStatus?: string | null
  failureCode?: string | null
  remark?: string | null
  createdAt: string
}

export interface PaymentResult {
  id: number
  paymentNo: string
  settlementId: number
  idempotencyKey: string
  amount: number
  provider: string
  status: PaymentStatus
  providerTransactionNo?: string | null
  providerStatus?: string | null
  failureCode?: string | null
  failureReason?: string | null
  requestedAt: string
  completedAt?: string | null
  history: PaymentHistory[]
}

export interface FinancialTransaction {
  id: number
  transactionNo: string
  transactionType: string
  direction: string
  amount: number
  status: string
  providerTransactionNo?: string | null
  occurredAt: string
}

export interface Reconciliation {
  id: number
  reconciliationNo: string
  settlementId: number
  settlementNo: string
  orderId: number
  orderNo: string
  expectedAmount: number
  actualAmount: number
  differenceAmount: number
  status: ReconciliationStatus
  checkedAt: string
  remark?: string | null
}

export interface SettlementListItem {
  id: number
  settlementNo: string
  orderId: number
  orderNo: string
  userId: number
  amount: number
  paymentAccountType: string
  paymentAccountMasked: string
  status: SettlementStatus
  failureCode?: string | null
  failureReason?: string | null
  paidAt?: string | null
  createdAt: string
}

export interface SettlementDetail extends SettlementListItem {
  paymentAccountId: number
  latestPayment?: PaymentResult | null
  financialTransaction?: FinancialTransaction | null
  reconciliation?: Reconciliation | null
  inventoryCount: number
  availableInventoryCount: number
  history: SettlementHistory[]
}

export interface SettlementQuery {
  status?: SettlementStatus
  orderId?: number
  userId?: number
  page?: number
  pageSize?: number
}

export interface ReconciliationQuery {
  status?: ReconciliationStatus
  page?: number
  pageSize?: number
}

export interface InventoryHistory {
  id: number
  oldStatus?: InventoryStatus | null
  newStatus: InventoryStatus
  operationType: string
  operatorType: string
  operatorId?: number | null
  remark?: string | null
  createdAt: string
}

export interface InventoryItem {
  id: number
  inventoryNo: string
  orderId: number
  orderNo: string
  orderCardId: number
  cardNoMasked: string
  productId: number
  productCode: string
  productName: string
  faceValue: number
  acquisitionCost: number
  status: InventoryStatus
  acquiredAt: string
  lockedAt?: string | null
  soldAt?: string | null
  invalidAt?: string | null
  expiredAt?: string | null
  updatedAt: string
  history: InventoryHistory[]
}

export interface InventoryQuery {
  status?: InventoryStatus
  productId?: number
  orderId?: number
  page?: number
  pageSize?: number
}
