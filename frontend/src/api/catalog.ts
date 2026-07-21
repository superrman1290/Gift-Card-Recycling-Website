import { http } from '@/api/http'
import type { ApiResponse } from '@/types/api'
import type {
  CardCategory,
  CardDenomination,
  CardProduct,
  CardQuote,
  CategoryPayload,
  DenominationPayload,
  ProductPayload,
  RecoveryRate,
  RecoveryRateHistory,
  RecoveryRatePayload,
} from '@/types/catalog'

export async function listCardCategories(): Promise<CardCategory[]> {
  const response = await http.get<ApiResponse<CardCategory[]>>('/cards/categories')
  return response.data.data
}

export async function listCardProducts(categoryId?: number): Promise<CardProduct[]> {
  const response = await http.get<ApiResponse<CardProduct[]>>('/cards/products', {
    params: categoryId ? { categoryId } : undefined,
  })
  return response.data.data
}

export async function getCardProduct(productId: number): Promise<CardProduct> {
  const response = await http.get<ApiResponse<CardProduct>>(`/cards/products/${productId}`)
  return response.data.data
}

export async function createQuote(payload: {
  cardProductId: number
  faceValue: number
  quantity: number
}): Promise<CardQuote> {
  const response = await http.post<ApiResponse<CardQuote>>('/quotes', payload)
  return response.data.data
}

export async function getQuote(quoteId: number): Promise<CardQuote> {
  const response = await http.get<ApiResponse<CardQuote>>(`/quotes/${quoteId}`)
  return response.data.data
}

export async function listAdminCategories(): Promise<CardCategory[]> {
  const response = await http.get<ApiResponse<CardCategory[]>>('/admin/card-catalog/categories')
  return response.data.data
}

export async function createCategory(payload: CategoryPayload): Promise<CardCategory> {
  const response = await http.post<ApiResponse<CardCategory>>('/admin/card-catalog/categories', payload)
  return response.data.data
}

export async function updateCategory(id: number, payload: CategoryPayload): Promise<CardCategory> {
  const response = await http.put<ApiResponse<CardCategory>>(`/admin/card-catalog/categories/${id}`, payload)
  return response.data.data
}

export async function setCategoryEnabled(id: number, enabled: boolean): Promise<CardCategory> {
  const response = await http.patch<ApiResponse<CardCategory>>(
    `/admin/card-catalog/categories/${id}/status`,
    { enabled },
  )
  return response.data.data
}

export async function listAdminProducts(categoryId?: number): Promise<CardProduct[]> {
  const response = await http.get<ApiResponse<CardProduct[]>>('/admin/card-catalog/products', {
    params: categoryId ? { categoryId } : undefined,
  })
  return response.data.data
}

export async function createProduct(payload: ProductPayload): Promise<CardProduct> {
  const response = await http.post<ApiResponse<CardProduct>>('/admin/card-catalog/products', payload)
  return response.data.data
}

export async function updateProduct(id: number, payload: ProductPayload): Promise<CardProduct> {
  const response = await http.put<ApiResponse<CardProduct>>(`/admin/card-catalog/products/${id}`, payload)
  return response.data.data
}

export async function setProductEnabled(id: number, enabled: boolean): Promise<CardProduct> {
  const response = await http.patch<ApiResponse<CardProduct>>(
    `/admin/card-catalog/products/${id}/status`,
    { enabled },
  )
  return response.data.data
}

export async function createDenomination(
  productId: number,
  payload: DenominationPayload,
): Promise<CardDenomination> {
  const response = await http.post<ApiResponse<CardDenomination>>(
    `/admin/card-catalog/products/${productId}/denominations`,
    payload,
  )
  return response.data.data
}

export async function updateDenomination(
  id: number,
  payload: DenominationPayload,
): Promise<CardDenomination> {
  const response = await http.put<ApiResponse<CardDenomination>>(
    `/admin/card-catalog/denominations/${id}`,
    payload,
  )
  return response.data.data
}

export async function setDenominationEnabled(
  id: number,
  enabled: boolean,
): Promise<CardDenomination> {
  const response = await http.patch<ApiResponse<CardDenomination>>(
    `/admin/card-catalog/denominations/${id}/status`,
    { enabled },
  )
  return response.data.data
}

export async function listRecoveryRates(productId?: number): Promise<RecoveryRate[]> {
  const response = await http.get<ApiResponse<RecoveryRate[]>>('/admin/recovery-rates', {
    params: productId ? { productId } : undefined,
  })
  return response.data.data
}

export async function upsertRecoveryRate(
  denominationId: number,
  payload: RecoveryRatePayload,
): Promise<RecoveryRate> {
  const response = await http.put<ApiResponse<RecoveryRate>>(
    `/admin/recovery-rates/${denominationId}`,
    payload,
  )
  return response.data.data
}

export async function listRecoveryRateHistory(productId?: number): Promise<RecoveryRateHistory[]> {
  const response = await http.get<ApiResponse<RecoveryRateHistory[]>>('/admin/recovery-rates/history', {
    params: productId ? { productId } : undefined,
  })
  return response.data.data
}
