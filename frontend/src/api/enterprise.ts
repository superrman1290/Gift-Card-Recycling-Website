import { http } from '@/api/http'
import type { ApiResponse, PageResponse } from '@/types/api'
import type {
  EnterpriseApiKey,
  EnterpriseApiLog,
  EnterpriseBatch,
  EnterpriseIpItem,
  EnterpriseMember,
  EnterpriseMemberRole,
  EnterpriseOverview,
  EnterpriseProfile,
  EnterpriseQuote,
  EnterpriseSettlement,
} from '@/types/enterprise'

export async function getEnterpriseOverview(): Promise<EnterpriseOverview> {
  const response = await http.get<ApiResponse<EnterpriseOverview>>('/enterprise')
  return response.data.data
}

export async function getEnterpriseProfile(): Promise<EnterpriseProfile> {
  const response = await http.get<ApiResponse<EnterpriseProfile>>('/enterprise/profile')
  return response.data.data
}

export async function listEnterpriseMembers(): Promise<EnterpriseMember[]> {
  const response = await http.get<ApiResponse<EnterpriseMember[]>>('/enterprise/members')
  return response.data.data
}

export async function addEnterpriseMember(
  mobile: string,
  roleCode: EnterpriseMemberRole,
): Promise<EnterpriseMember> {
  const response = await http.post<ApiResponse<EnterpriseMember>>('/enterprise/members', {
    mobile,
    roleCode,
  })
  return response.data.data
}

export async function updateEnterpriseMemberStatus(
  memberId: number,
  status: 'ACTIVE' | 'DISABLED',
): Promise<EnterpriseMember> {
  const response = await http.patch<ApiResponse<EnterpriseMember>>(
    `/enterprise/members/${memberId}/status`,
    { status },
  )
  return response.data.data
}

export async function quoteEnterpriseBatch(
  items: Array<{ cardProductCode: string; faceValue: number; quantity: number }>,
): Promise<EnterpriseQuote> {
  const response = await http.post<ApiResponse<EnterpriseQuote>>('/enterprise/quotes', { items })
  return response.data.data
}

export async function createEnterpriseBatch(payload: {
  batchNo: string
  idempotencyKey: string
  cards: Array<{ cardProductCode: string; cardNo: string; cardPassword: string; faceValue: number }>
}): Promise<EnterpriseBatch> {
  const response = await http.post<ApiResponse<EnterpriseBatch>>('/enterprise/batches', payload)
  return response.data.data
}

export async function importEnterpriseBatch(
  batchNo: string,
  idempotencyKey: string,
  file: File,
): Promise<EnterpriseBatch> {
  const form = new FormData()
  form.append('file', file)
  const response = await http.post<ApiResponse<EnterpriseBatch>>('/enterprise/batches/import', form, {
    params: { batchNo, idempotencyKey },
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return response.data.data
}

export async function listEnterpriseBatches(
  page = 1,
): Promise<PageResponse<EnterpriseBatch>> {
  const response = await http.get<ApiResponse<PageResponse<EnterpriseBatch>>>('/enterprise/batches', {
    params: { page, pageSize: 20 },
  })
  return response.data.data
}

export async function getEnterpriseBatch(batchId: number): Promise<EnterpriseBatch> {
  const response = await http.get<ApiResponse<EnterpriseBatch>>(`/enterprise/batches/${batchId}`)
  return response.data.data
}

export async function listEnterpriseApiKeys(): Promise<EnterpriseApiKey[]> {
  const response = await http.get<ApiResponse<EnterpriseApiKey[]>>('/enterprise/api-keys')
  return response.data.data
}

export async function createEnterpriseApiKey(
  name: string,
): Promise<{ apiKey: EnterpriseApiKey; apiSecret: string }> {
  const response = await http.post<
    ApiResponse<{ apiKey: EnterpriseApiKey; apiSecret: string }>
  >('/enterprise/api-keys', { name })
  return response.data.data
}

export async function revokeEnterpriseApiKey(keyId: number): Promise<void> {
  await http.post(`/enterprise/api-keys/${keyId}/revoke`)
}

export async function listEnterpriseIps(): Promise<EnterpriseIpItem[]> {
  const response = await http.get<ApiResponse<EnterpriseIpItem[]>>('/enterprise/ip-whitelist')
  return response.data.data
}

export async function addEnterpriseIp(ipAddress: string, remark?: string): Promise<void> {
  await http.post('/enterprise/ip-whitelist', { ipAddress, remark })
}

export async function deleteEnterpriseIp(itemId: number): Promise<void> {
  await http.delete(`/enterprise/ip-whitelist/${itemId}`)
}

export async function listEnterpriseApiLogs(page = 1): Promise<PageResponse<EnterpriseApiLog>> {
  const response = await http.get<ApiResponse<PageResponse<EnterpriseApiLog>>>('/enterprise/api-logs', {
    params: { page, pageSize: 20 },
  })
  return response.data.data
}

export async function listEnterpriseSettlements(
  page = 1,
): Promise<PageResponse<EnterpriseSettlement>> {
  const response = await http.get<ApiResponse<PageResponse<EnterpriseSettlement>>>(
    '/enterprise/settlements',
    { params: { page, pageSize: 20 } },
  )
  return response.data.data
}

export async function exportEnterpriseTransactions(): Promise<Blob> {
  const response = await http.get('/enterprise/transactions/export', { responseType: 'blob' })
  return response.data as Blob
}

export async function listAdminEnterprises(
  status?: string,
): Promise<PageResponse<EnterpriseProfile>> {
  const response = await http.get<ApiResponse<PageResponse<EnterpriseProfile>>>('/admin/enterprises', {
    params: { status, page: 1, pageSize: 100 },
  })
  return response.data.data
}

export async function reviewEnterprise(
  enterpriseId: number,
  decision: 'APPROVED' | 'REJECTED',
  reason?: string,
): Promise<void> {
  await http.post(`/admin/enterprises/${enterpriseId}/review`, { decision, reason })
}
