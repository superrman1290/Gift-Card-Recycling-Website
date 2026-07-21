import { describe, expect, it } from 'vitest'

import { formatDateTime, formatMoney } from './format'

describe('formatMoney', () => {
  it('keeps two decimal places for valid amounts', () => {
    expect(formatMoney('940')).toBe('940.00')
    expect(formatMoney(1000.5)).toBe('1,000.50')
  })

  it('returns a placeholder for invalid values', () => {
    expect(formatMoney('not-a-number')).toBe('--')
  })
})

describe('formatDateTime', () => {
  it('formats local and offset ISO timestamps to seconds', () => {
    expect(formatDateTime('2026-07-21T16:00:31.272')).toBe('2026-07-21 16:00:31')
    expect(formatDateTime('2026-07-21T16:00:31+08:00')).toBe('2026-07-21 16:00:31')
  })

  it('returns a placeholder for missing or invalid timestamps', () => {
    expect(formatDateTime(null)).toBe('--')
    expect(formatDateTime('invalid')).toBe('--')
  })
})
