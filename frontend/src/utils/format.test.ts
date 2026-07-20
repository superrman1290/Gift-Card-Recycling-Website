import { describe, expect, it } from 'vitest'

import { formatMoney } from './format'

describe('formatMoney', () => {
  it('keeps two decimal places for valid amounts', () => {
    expect(formatMoney('940')).toBe('940.00')
    expect(formatMoney(1000.5)).toBe('1,000.50')
  })

  it('returns a placeholder for invalid values', () => {
    expect(formatMoney('not-a-number')).toBe('--')
  })
})

