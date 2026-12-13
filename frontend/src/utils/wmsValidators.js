/**
 * Client-side validation helpers for SKUs, barcodes, GSTINs, date ranges, and stock quantities.
 */

const SKU_PATTERN = /^[A-Z0-9][A-Z0-9-_]{2,59}$/;
const BARCODE_PATTERN = /^[0-9]{6,18}$/;
const GSTIN_PATTERN = /^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$/;

export function validateSkuFormat(sku) {
  const normalized = String(sku || '').trim().toUpperCase();
  if (!SKU_PATTERN.test(normalized)) {
    return { valid: false, message: 'SKU must be 3-60 alphanumeric characters (- or _ allowed)' };
  }
  return { valid: true, value: normalized };
}

export function validateBarcodeFormat(barcode) {
  const trimmed = String(barcode || '').trim();
  if (!trimmed) {
    return { valid: true, value: '' };
  }
  if (!BARCODE_PATTERN.test(trimmed)) {
    return { valid: false, message: 'Barcode must contain 6 to 18 numeric digits' };
  }
  return { valid: true, value: trimmed };
}

export function validateGstin(gstin) {
  const normalized = String(gstin || '').trim().toUpperCase();
  if (!GSTIN_PATTERN.test(normalized)) {
    return { valid: false, message: 'Invalid 15-character Indian GSTIN format' };
  }
  return { valid: true, value: normalized };
}

export function validateTimeWindow(startIso, endIso) {
  if (!startIso || !endIso) {
    return { valid: false, message: 'Both start and end timestamps are required' };
  }
  const start = new Date(startIso);
  const end = new Date(endIso);
  if (Number.isNaN(start.getTime()) || Number.isNaN(end.getTime())) {
    return { valid: false, message: 'Invalid date/time format' };
  }
  if (end <= start) {
    return { valid: false, message: 'End time must be strictly after start time' };
  }
  return { valid: true, durationMinutes: Math.round((end.getTime() - start.getTime()) / 60000) };
}

export function validateReorderThresholds(safetyStock, reorderPoint, maxStockLevel) {
  const safety = Number(safetyStock);
  const reorder = Number(reorderPoint);
  const max = Number(maxStockLevel);

  if ([safety, reorder, max].some((n) => !Number.isFinite(n) || n < 0)) {
    return { valid: false, message: 'Threshold values must be non-negative numbers' };
  }
  if (reorder < safety) {
    return { valid: false, message: 'Reorder point must be greater than or equal to safety stock' };
  }
  if (max < reorder || max < 1) {
    return { valid: false, message: 'Max stock level must be at least equal to reorder point' };
  }
  return { valid: true };
}
