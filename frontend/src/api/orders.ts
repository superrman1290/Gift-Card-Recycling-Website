import { http } from '@/api/http'
import type { ApiResponse, PageResponse } from '@/types/api'
import type {
  CreateOrderPayload,
  OrderDetail,
  OrderListItem,
  OrderQuery,
  OrderStatus,
} from '@/types/orders'

const DEVICE_ID_KEY = 'shouka.device.id'

function deviceId(): string {
  const existing = localStorage.getItem(DEVICE_ID_KEY)
  if (existing) return existing
  const created = crypto.randomUUID()
  localStorage.setItem(DEVICE_ID_KEY, created)
  return created
}

export async function createOrder(payload: CreateOrderPayload): Promise<OrderDetail> {
  const response = await http.post<ApiResponse<OrderDetail>>('/users/me/orders', payload, {
    headers: { 'X-Device-Id': deviceId() },
  })
  return response.data.data
}

export async function listMyOrders(params: {
  status?: OrderStatus
  page?: number
  pageSize?: number
} = {}): Promise<PageResponse<OrderListItem>> {
  const response = await http.get<ApiResponse<PageResponse<OrderListItem>>>('/users/me/orders', {
    params,
  })
  return response.data.data
}

export async function getMyOrder(orderId: number): Promise<OrderDetail> {
  const response = await http.get<ApiResponse<OrderDetail>>(`/users/me/orders/${orderId}`)
  return response.data.data
}

export async function listAdminOrders(params: OrderQuery = {}): Promise<PageResponse<OrderListItem>> {
  const response = await http.get<ApiResponse<PageResponse<OrderListItem>>>('/admin/orders', {
    params,
  })
  return response.data.data
}

export async function getAdminOrder(orderId: number): Promise<OrderDetail> {
  const response = await http.get<ApiResponse<OrderDetail>>(`/admin/orders/${orderId}`)
  return response.data.data
}
