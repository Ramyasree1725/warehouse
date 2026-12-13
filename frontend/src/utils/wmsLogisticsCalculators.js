/**
 * Pure domain calculation utilities for Enterprise WMS logistics operations:
 * EOQ & safety stock, dimensional weight, pallet cube utilization,
 * Mean Kinetic Temperature (MKT), ABC-XYZ velocity scoring, and SLA turnaround KPIs.
 */

export function calculateDimensionalWeightKg(lengthCm, widthCm, heightCm, divisor = 5000) {
  const l = Number(lengthCm);
  const w = Number(widthCm);
  const h = Number(heightCm);
  const div = Number(divisor);
  if (![l, w, h, div].every((n) => Number.isFinite(n) && n > 0)) {
    return 0;
  }
  return Number(((l * w * h) / div).toFixed(3));
}

export function calculateBillableWeightKg(grossWeightKg, dimWeightKg) {
  const gross = Math.max(0, Number(grossWeightKg || 0));
  const dim = Math.max(0, Number(dimWeightKg || 0));
  return Number(Math.max(gross, dim).toFixed(3));
}

export function calculateEoqUnits(annualDemand, orderingCostInr, holdingCostPerUnitInr) {
  const d = Number(annualDemand);
  const s = Number(orderingCostInr);
  const h = Number(holdingCostPerUnitInr);
  if (![d, s, h].every((n) => Number.isFinite(n) && n > 0)) {
    return 0;
  }
  return Math.ceil(Math.sqrt((2 * d * s) / h));
}

export function calculateSafetyStockUnits(maxDailyUsage, maxLeadTimeDays, avgDailyUsage, avgLeadTimeDays) {
  const maxD = Number(maxDailyUsage || 0);
  const maxL = Number(maxLeadTimeDays || 0);
  const avgD = Number(avgDailyUsage || 0);
  const avgL = Number(avgLeadTimeDays || 0);
  if ([maxD, maxL, avgD, avgL].some((n) => !Number.isFinite(n) || n < 0)) {
    return 0;
  }
  return Math.max(0, Math.ceil(maxD * maxL - avgD * avgL));
}

export function calculateReorderPoint(avgDailyUsage, leadTimeDays, safetyStockUnits) {
  const demandDuringLead = Math.max(0, Number(avgDailyUsage || 0)) * Math.max(0, Number(leadTimeDays || 0));
  return Math.ceil(demandDuringLead + Math.max(0, Number(safetyStockUnits || 0)));
}

export function calculateMeanKineticTempCelsius(temperaturesCelsius = []) {
  const valid = temperaturesCelsius
    .map((t) => Number(t))
    .filter((t) => Number.isFinite(t) && t > -272);
  if (valid.length === 0) {
    return 0;
  }
  const deltaHOverR = 10000;
  const kelvinOffset = 273.15;
  const sumExp = valid.reduce((acc, tempC) => {
    const kelvin = tempC + kelvinOffset;
    return acc + Math.exp(-deltaHOverR / kelvin);
  }, 0);
  const meanExp = sumExp / valid.length;
  if (meanExp <= 0) {
    return 0;
  }
  const mktKelvin = -deltaHOverR / Math.log(meanExp);
  return Number((mktKelvin - kelvinOffset).toFixed(2));
}

export function classifyAbcVelocity(items = [], metricKey = 'dailyPickHits') {
  const sorted = [...items].sort((a, b) => Number(b[metricKey] || 0) - Number(a[metricKey] || 0));
  const total = sorted.reduce((acc, item) => acc + Math.max(0, Number(item[metricKey] || 0)), 0);
  if (total <= 0) {
    return sorted.map((item) => ({ ...item, abcClass: 'C' }));
  }

  let cumulative = 0;
  return sorted.map((item) => {
    cumulative += Math.max(0, Number(item[metricKey] || 0));
    const share = cumulative / total;
    let abcClass = 'C';
    if (share <= 0.7) abcClass = 'A';
    else if (share <= 0.9) abcClass = 'B';
    return { ...item, abcClass };
  });
}

export function estimateFreightQuoteBreakdown({
  baseChargeInr,
  perKgRateInr,
  billableWeightKg,
  fuelSurchargePct = 12.5,
}) {
  const base = Math.max(0, Number(baseChargeInr || 0));
  const perKg = Math.max(0, Number(perKgRateInr || 0));
  const weight = Math.max(0, Number(billableWeightKg || 0));
  const fuelPct = Math.max(0, Number(fuelSurchargePct || 0));

  const baseFreightInr = Number((base + perKg * weight).toFixed(2));
  const fuelSurchargeInr = Number(((baseFreightInr * fuelPct) / 100).toFixed(2));
  const totalFreightInr = Number((baseFreightInr + fuelSurchargeInr).toFixed(2));

  return {
    baseFreightInr,
    fuelSurchargeInr,
    totalFreightInr,
  };
}

export function calculatePalletLayerFit({
  palletLengthCm = 120,
  palletWidthCm = 100,
  caseLengthCm,
  caseWidthCm,
}) {
  const cL = Number(caseLengthCm);
  const cW = Number(caseWidthCm);
  if (!Number.isFinite(cL) || !Number.isFinite(cW) || cL <= 0 || cW <= 0) {
    return { casesPerLayer: 0, orientation: 'NONE' };
  }

  const normalFit = Math.floor(palletLengthCm / cL) * Math.floor(palletWidthCm / cW);
  const rotatedFit = Math.floor(palletLengthCm / cW) * Math.floor(palletWidthCm / cL);

  if (rotatedFit > normalFit) {
    return { casesPerLayer: rotatedFit, orientation: 'ROTATED_90' };
  }
  return { casesPerLayer: normalFit, orientation: 'STANDARD' };
}

export function summarizeCrossDockSla(orders = []) {
  const completed = orders.filter((o) => o.actualArrivalAt && o.dispatchedAt && o.targetDispatchAt);
  if (completed.length === 0) {
    return { completedCount: 0, onTimeCount: 0, slaPercent: 100, avgMinutes: 0 };
  }

  let onTimeCount = 0;
  let totalMinutes = 0;
  for (const ord of completed) {
    const arrival = new Date(ord.actualArrivalAt).getTime();
    const dispatched = new Date(ord.dispatchedAt).getTime();
    const target = new Date(ord.targetDispatchAt).getTime();
    if (dispatched <= target) {
      onTimeCount += 1;
    }
    totalMinutes += Math.max(1, (dispatched - arrival) / 60000);
  }

  return {
    completedCount: completed.length,
    onTimeCount,
    slaPercent: Number(((onTimeCount * 100) / completed.length).toFixed(1)),
    avgMinutes: Number((totalMinutes / completed.length).toFixed(1)),
  };
}
