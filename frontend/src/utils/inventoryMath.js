/**
 * Client-side inventory planning, Pareto ABC, capacity utilization, and EOQ helpers.
 */

export function computeAvailableToPromise(onHand, reserved) {
  const oh = Number(onHand ?? 0);
  const res = Number(reserved ?? 0);
  if (!Number.isFinite(oh) || !Number.isFinite(res)) return 0;
  return Math.max(0, oh - res);
}

export function computeDaysOfCover(atp, avgDailyDemand) {
  const stock = Math.max(0, Number(atp ?? 0));
  const demand = Number(avgDailyDemand ?? 0);
  if (!Number.isFinite(demand) || demand <= 0) return Infinity;
  return Number((stock / demand).toFixed(1));
}

export function computeEconomicOrderQty(annualDemand, unitCost, orderingCost = 250, holdingRate = 0.22) {
  const demand = Number(annualDemand ?? 0);
  const cost = Number(unitCost ?? 0);
  if (!Number.isFinite(demand) || demand <= 0 || !Number.isFinite(cost) || cost <= 0) {
    return 25;
  }
  const holdingCost = Math.max(1, cost * holdingRate);
  return Math.max(10, Math.ceil(Math.sqrt((2 * demand * orderingCost) / holdingCost)));
}

export function computeSafetyStock(avgDailyDemand, leadTimeDays, serviceFactor = 1.65) {
  const demand = Number(avgDailyDemand ?? 0);
  const lead = Number(leadTimeDays ?? 0);
  if (!Number.isFinite(demand) || demand <= 0 || !Number.isFinite(lead) || lead <= 0) {
    return 5;
  }
  return Math.max(5, Math.ceil(serviceFactor * demand * Math.sqrt(lead)));
}

export function computeUtilizationPercent(usedUnits, capacityUnits) {
  const cap = Number(capacityUnits ?? 0);
  const used = Math.max(0, Number(usedUnits ?? 0));
  if (!Number.isFinite(cap) || cap <= 0) return 0;
  return Number(((used * 100) / cap).toFixed(2));
}

export function summarizeAbcDistribution(items = []) {
  const counts = { CLASS_A: 0, CLASS_B: 0, CLASS_C: 0 };
  const values = { CLASS_A: 0, CLASS_B: 0, CLASS_C: 0 };

  for (const item of items) {
    const tier = item?.classification;
    if (tier && tier in counts) {
      counts[tier] += 1;
      values[tier] += Number(item.inventoryValue ?? 0);
    }
  }

  return [
    { tier: 'Class A (80%)', code: 'CLASS_A', skus: counts.CLASS_A, value: Number(values.CLASS_A.toFixed(2)) },
    { tier: 'Class B (15%)', code: 'CLASS_B', skus: counts.CLASS_B, value: Number(values.CLASS_B.toFixed(2)) },
    { tier: 'Class C (5%)', code: 'CLASS_C', skus: counts.CLASS_C, value: Number(values.CLASS_C.toFixed(2)) },
  ];
}

export function filterBySearchTerm(rows = [], term = '', keys = []) {
  const normalized = String(term || '').trim().toLowerCase();
  if (!normalized) return rows;
  return rows.filter((row) =>
    keys.some((k) => String(row?.[k] ?? '').toLowerCase().includes(normalized))
  );
}
