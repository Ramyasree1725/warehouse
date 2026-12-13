import { describe, expect, it } from 'vitest';
import {
  buildCsvDocument,
  formatCurrencyInr,
  formatInteger,
  formatPercent,
  getStatusBadgeStyle,
} from '../utils/wmsFormatters';

describe('wmsFormatters utilities', () => {
  it('formats INR currency, integers, and percentages cleanly', () => {
    expect(formatCurrencyInr(1250)).toContain('₹');
    expect(formatCurrencyInr(null)).toBe('₹0.00');
    expect(formatInteger(1500)).toContain('1,500');
    expect(formatPercent(96.456, 1)).toBe('96.5%');
  });

  it('returns status badge styles for known and unknown statuses', () => {
    expect(getStatusBadgeStyle('CRITICAL').color).toBe('#fca5a5');
    expect(getStatusBadgeStyle('COMPLETED').color).toBe('#6ee7b7');
    expect(getStatusBadgeStyle('UNKNOWN_STATE').background).toBe('#1e293b');
  });

  it('serializes CSV documents with proper quote escaping', () => {
    const csv = buildCsvDocument(
      ['SKU', 'Name', 'Qty'],
      [
        ['SKU-1', 'Sensor, Pro', 10],
        ['SKU-2', 'Bolt "M8"', 25],
      ]
    );
    const lines = csv.split('\n');
    expect(lines).toHaveLength(3);
    expect(lines[1]).toBe('SKU-1,"Sensor, Pro",10');
    expect(lines[2]).toBe('SKU-2,"Bolt ""M8""",25');
  });
});
