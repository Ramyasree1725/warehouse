import { describe, expect, it } from 'vitest';
import {
  computeAvailableToPromise,
  computeDaysOfCover,
  computeEconomicOrderQty,
  computeSafetyStock,
  computeUtilizationPercent,
  filterBySearchTerm,
  summarizeAbcDistribution,
} from '../utils/inventoryMath';

describe('inventoryMath utilities', () => {
  it('computes available-to-promise safely without negative values', () => {
    expect(computeAvailableToPromise(120, 35)).toBe(85);
    expect(computeAvailableToPromise(10, 25)).toBe(0);
    expect(computeAvailableToPromise(null, undefined)).toBe(0);
  });

  it('computes days of cover and handles zero demand', () => {
    expect(computeDaysOfCover(50, 2.5)).toBe(20);
    expect(computeDaysOfCover(50, 0)).toBe(Infinity);
  });

  it('computes EOQ and safety stock bounds', () => {
    expect(computeEconomicOrderQty(1200, 500)).toBeGreaterThanOrEqual(10);
    expect(computeEconomicOrderQty(0, 0)).toBe(25);
    expect(computeSafetyStock(4, 9)).toBe(20);
    expect(computeSafetyStock(0, 5)).toBe(5);
  });

  it('computes utilization percentage and ABC distribution summary', () => {
    expect(computeUtilizationPercent(250, 500)).toBe(50);
    expect(computeUtilizationPercent(100, 0)).toBe(0);

    const summary = summarizeAbcDistribution([
      { classification: 'CLASS_A', inventoryValue: 80000 },
      { classification: 'CLASS_B', inventoryValue: 15000 },
      { classification: 'CLASS_C', inventoryValue: 5000 },
    ]);
    expect(summary).toHaveLength(3);
    expect(summary[0].skus).toBe(1);
    expect(summary[0].value).toBe(80000);
  });

  it('filters rows by search term across multiple keys', () => {
    const rows = [
      { sku: 'WMS-SKU-0001', name: 'Bosch Sensor' },
      { sku: 'WMS-SKU-0002', name: 'Siemens Relay' },
    ];
    expect(filterBySearchTerm(rows, 'siemens', ['sku', 'name'])).toHaveLength(1);
    expect(filterBySearchTerm(rows, '', ['sku', 'name'])).toHaveLength(2);
  });
});
