import { http } from '@/api/http'
import type { ApiResponse, PageResponse } from '@/types/api'
import type {
  InventoryItem,
  InventoryQuery,
  InventoryStatus,
  Reconciliation,
  ReconciliationQuery,
  SettlementDetail,
  SettlementListItem,
  SettlementQuery,
} from '@/types/settlement'

export async function listSettlements(
  params: SettlementQuery = {},
): Promise<PageResponse<SettlementListItem>> {
  const response = await http.get<ApiResponse<PageResponse<SettlementListItem>>>(
    '/admin/settlements',
    { params },
  )
  return response.data.data
}

export async function getSettlement(settlementId: number): Promise<SettlementDetail> {
  const response = await http.get<ApiResponse<SettlementDetail>>(
    `/admin/settlements/${settlementId}`,
  )
  return response.data.data
}

export async function createSettlement(orderId: number): Promise<SettlementDetail> {
  const response = await http.post<ApiResponse<SettlementDetail>>('/admin/settlements', { orderId })
  return response.data.data
}

export async function paySettlement(
  settlementId: number,
  idempotencyKey: string,
): Promise<SettlementDetail> {
  const response = await http.post<ApiResponse<SettlementDetail>>(
    `/admin/settlements/${settlementId}/payments`,
    { idempotencyKey },
  )
  return response.data.data
}

export async function listReconciliations(
  params: ReconciliationQuery = {},
): Promise<PageResponse<Reconciliation>> {
  const response = await http.get<ApiResponse<PageResponse<Reconciliation>>>(
    '/admin/reconciliations',
    { params },
  )
  return response.data.data
}

export async function getMySettlement(orderId: number): Promise<SettlementDetail> {
  const response = await http.get<ApiResponse<SettlementDetail>>(
    `/users/me/orders/${orderId}/settlement`,
  )
  return response.data.data
}

export async function listInventory(
  params: InventoryQuery = {},
): Promise<PageResponse<InventoryItem>> {
  const response = await http.get<ApiResponse<PageResponse<InventoryItem>>>('/admin/inventory', {
    params,
  })
  return response.data.data
}

export async function getInventory(inventoryId: number): Promise<InventoryItem> {
  const response = await http.get<ApiResponse<InventoryItem>>(`/admin/inventory/${inventoryId}`)
  return response.data.data
}

export async function updateInventoryStatus(
  inventoryId: number,
  status: InventoryStatus,
  remark?: string,
): Promise<InventoryItem> {
  const response = await http.patch<ApiResponse<InventoryItem>>(
    `/admin/inventory/${inventoryId}/status`,
    { status, remark },
  )
  return response.data.data
}
