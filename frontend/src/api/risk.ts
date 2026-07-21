import { http } from '@/api/http'
import type { ApiResponse, PageResponse } from '@/types/api'
import type {
  Appeal,
  AppealDecision,
  RiskDecision,
  RiskLevel,
  RiskReview,
  RiskReviewStatus,
  VerificationTask,
} from '@/types/risk'

export async function listRiskReviews(params: {
  status?: RiskReviewStatus
  riskLevel?: RiskLevel
  page?: number
  pageSize?: number
} = {}): Promise<PageResponse<RiskReview>> {
  const response = await http.get<ApiResponse<PageResponse<RiskReview>>>('/admin/risk-reviews', { params })
  return response.data.data
}

export async function getRiskReview(reviewId: number): Promise<RiskReview> {
  const response = await http.get<ApiResponse<RiskReview>>(`/admin/risk-reviews/${reviewId}`)
  return response.data.data
}

export async function reviewRisk(
  reviewId: number,
  payload: { result: RiskDecision; remark?: string },
): Promise<RiskReview> {
  const response = await http.patch<ApiResponse<RiskReview>>(`/admin/risk-reviews/${reviewId}`, payload)
  return response.data.data
}

export async function listVerificationTasks(params: {
  status?: string
  page?: number
  pageSize?: number
} = {}): Promise<PageResponse<VerificationTask>> {
  const response = await http.get<ApiResponse<PageResponse<VerificationTask>>>('/admin/verification-tasks', { params })
  return response.data.data
}

export async function submitAppeal(orderId: number, reason: string): Promise<Appeal> {
  const response = await http.post<ApiResponse<Appeal>>(`/users/me/orders/${orderId}/appeal`, { reason })
  return response.data.data
}

export async function getMyAppeal(orderId: number): Promise<Appeal> {
  const response = await http.get<ApiResponse<Appeal>>(`/users/me/orders/${orderId}/appeal`)
  return response.data.data
}

export async function listAppeals(params: {
  status?: string
  page?: number
  pageSize?: number
} = {}): Promise<PageResponse<Appeal>> {
  const response = await http.get<ApiResponse<PageResponse<Appeal>>>('/admin/appeals', { params })
  return response.data.data
}

export async function reviewAppeal(
  appealId: number,
  payload: { result: AppealDecision; remark?: string },
): Promise<Appeal> {
  const response = await http.patch<ApiResponse<Appeal>>(`/admin/appeals/${appealId}`, payload)
  return response.data.data
}
