import { describe, expect, it } from 'vitest';
import {
  validateBarcodeFormat,
  validateGstin,
  validateReorderThresholds,
  validateSkuFormat,
  validateTimeWindow,
} from '../utils/wmsValidators';

describe('wmsValidators utilities', () => {
  it('validates and normalizes SKU and barcode formats', () => {
    expect(validateSkuFormat(' wms-sku-0001 ')).toEqual({ valid: true, value: 'WMS-SKU-0001' });
    expect(validateSkuFormat('a')).toMatchObject({ valid: false });

    expect(validateBarcodeFormat('')).toEqual({ valid: true, value: '' });
    expect(validateBarcodeFormat('890100000001')).toEqual({ valid: true, value: '890100000001' });
    expect(validateBarcodeFormat('ABC12')).toMatchObject({ valid: false });
  });

  it('validates GSTIN format', () => {
    expect(validateGstin('36aabcs1001f1z5')).toEqual({ valid: true, value: '36AABCS1001F1Z5' });
    expect(validateGstin('INVALID-GSTIN')).toMatchObject({ valid: false });
  });

  it('validates dock time windows and reorder threshold ordering', () => {
    expect(validateTimeWindow('2026-12-20T09:00:00', '2026-12-20T10:30:00')).toEqual({
      valid: true,
      durationMinutes: 90,
    });
    expect(validateTimeWindow('2026-12-20T12:00:00', '2026-12-20T10:00:00')).toMatchObject({
      valid: false,
    });

    expect(validateReorderThresholds(10, 25, 200)).toEqual({ valid: true });
    expect(validateReorderThresholds(30, 20, 200)).toMatchObject({ valid: false });
    expect(validateReorderThresholds(10, 50, 40)).toMatchObject({ valid: false });
  });
});
