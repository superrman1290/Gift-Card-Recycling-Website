const moneyFormatter = new Intl.NumberFormat('zh-CN', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

export function formatMoney(value: number | string): string {
  const numericValue = typeof value === 'string' ? Number(value) : value
  if (!Number.isFinite(numericValue)) {
    return '--'
  }
  return moneyFormatter.format(numericValue)
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) return '--'
  const match = value.match(/^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2}:\d{2})/)
  return match ? `${match[1]} ${match[2]}` : '--'
}

export function formatRate(value: number | string): string {
  const numericValue = typeof value === 'string' ? Number(value) : value
  return Number.isFinite(numericValue) ? `${(numericValue * 100).toFixed(2)}%` : '--'
}
