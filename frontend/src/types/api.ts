export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  requestId: string
  timestamp: string
}

export interface PageResponse<T> {
  records: T[]
  page: number
  pageSize: number
  total: number
}

