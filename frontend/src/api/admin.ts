import { http } from '@/api/http'
import type { ApiResponse, PageResponse } from '@/types/api'

export interface ProductRanking {
  productId: number
  productCode: string
  productName: string
  orderCount: number
  transactionAmount: number
}

export interface AdminStatistics {
  registeredUsers: number
  verifiedUsers: number
  enterprises: number
  orders: number
  transactionAmount: number
  paidAmount: number
  verificationSuccessRate: number
  verificationFailureRate: number
  riskInterceptions: number
  inventoryCount: number
  inventoryFaceValue: number
  estimatedMargin: number
  productRanking: ProductRanking[]
}

export interface AdminUser {
  id: number
  mobile: string
  nickname: string
  status: string
  roles: string[]
  identityStatus: string
  createdAt: string
}

export interface Ticket {
  id: number
  ticketNo: string
  userId?: number
  orderId?: number
  subject: string
  content: string
  status: string
  assigneeId?: number
  resolution?: string
  createdAt: string
  resolvedAt?: string
}

export interface BlacklistItem {
  id: number
  targetType: string
  targetValue: string
  reason: string
  status: string
  createdBy: number
  createdAt: string
  liftedAt?: string
}

export interface AdminLog {
  id: number
  operatorId: number
  operationType: string
  resourceType: string
  resourceId?: string
  detail?: string
  requestId?: string
  remoteIp?: string
  createdAt: string
}

export async function getAdminStatistics(): Promise<AdminStatistics> {
  const response = await http.get<ApiResponse<AdminStatistics>>('/admin/statistics')
  return response.data.data
}

export async function listAdminUsers(params: { keyword?: string; page?: number; pageSize?: number } = {}): Promise<PageResponse<AdminUser>> {
  const response = await http.get<ApiResponse<PageResponse<AdminUser>>>('/admin/users', { params })
  return response.data.data
}

export async function listTickets(params: { status?: string; page?: number; pageSize?: number } = {}): Promise<PageResponse<Ticket>> {
  const response = await http.get<ApiResponse<PageResponse<Ticket>>>('/admin/tickets', { params })
  return response.data.data
}

export async function createTicket(payload: Pick<Ticket, 'userId' | 'orderId' | 'subject' | 'content'>): Promise<Ticket> {
  const response = await http.post<ApiResponse<Ticket>>('/admin/tickets', payload)
  return response.data.data
}

export async function updateTicket(ticketId: number, payload: { status: string; resolution?: string }): Promise<Ticket> {
  const response = await http.patch<ApiResponse<Ticket>>(`/admin/tickets/${ticketId}`, payload)
  return response.data.data
}

export async function listBlacklists(params: { status?: string; page?: number; pageSize?: number } = {}): Promise<PageResponse<BlacklistItem>> {
  const response = await http.get<ApiResponse<PageResponse<BlacklistItem>>>('/admin/blacklists', { params })
  return response.data.data
}

export async function createBlacklist(payload: { targetType: string; targetValue: string; reason: string }): Promise<BlacklistItem> {
  const response = await http.post<ApiResponse<BlacklistItem>>('/admin/blacklists', payload)
  return response.data.data
}

export async function updateBlacklist(id: number, status: string): Promise<BlacklistItem> {
  const response = await http.patch<ApiResponse<BlacklistItem>>(`/admin/blacklists/${id}`, { status })
  return response.data.data
}

export async function listAdminLogs(audit: boolean, params: { page?: number; pageSize?: number } = {}): Promise<PageResponse<AdminLog>> {
  const response = await http.get<ApiResponse<PageResponse<AdminLog>>>(audit ? '/admin/audit-logs' : '/admin/operation-logs', { params })
  return response.data.data
}

export async function viewSensitiveCard(cardId: number, reason: string): Promise<{ cardId: number; orderId: number; cardNo: string; cardPassword: string }> {
  const response = await http.post<ApiResponse<{ cardId: number; orderId: number; cardNo: string; cardPassword: string }>>(
    `/admin/orders/cards/${cardId}/sensitive-view`, { confirmed: true, reason },
  )
  return response.data.data
}
