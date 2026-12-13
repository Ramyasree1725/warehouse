import { api } from './api';

const unwrap = (promise) => promise.then((res) => res.data.data);

/**
 * Frontend API client for extended Enterprise WMS modules:
 * Cross-Docking, Cold Chain & Hazmat Telemetry, Slotting Optimization,
 * Automated Cartonization & Freight Rating, and Reverse Logistics RMA Inspection.
 */
export const extendedWmsApi = {
  // Cross-Docking
  getCrossDockSummary: () => unwrap(api.get('/cross-dock/summary')),
  listStagingLanes: (warehouseId) =>
    unwrap(api.get('/cross-dock/lanes', { params: warehouseId ? { warehouseId } : {} })),
  createStagingLane: (payload) => unwrap(api.post('/cross-dock/lanes', payload)),
  updateStagingLaneStatus: (laneId, status) =>
    unwrap(api.patch(`/cross-dock/lanes/${laneId}/status`, { status })),
  listCrossDockOrders: (warehouseId) =>
    unwrap(api.get('/cross-dock/orders', { params: warehouseId ? { warehouseId } : {} })),
  getCrossDockOrder: (orderId) => unwrap(api.get(`/cross-dock/orders/${orderId}`)),
  createCrossDockOrder: (payload) => unwrap(api.post('/cross-dock/orders', payload)),
  assignCrossDockLane: (orderId, payload) =>
    unwrap(api.post(`/cross-dock/orders/${orderId}/assign-lane`, payload)),
  receiveCrossDockScan: (orderId, payload) =>
    unwrap(api.post(`/cross-dock/orders/${orderId}/receive-scan`, payload)),
  loadCrossDockOutbound: (orderId, payload) =>
    unwrap(api.post(`/cross-dock/orders/${orderId}/load-outbound`, payload)),
  dispatchCrossDockOrder: (orderId) =>
    unwrap(api.patch(`/cross-dock/orders/${orderId}/dispatch`)),
  flagCrossDockException: (orderId, payload) =>
    unwrap(api.post(`/cross-dock/orders/${orderId}/exception`, payload)),

  // Cold Chain & Hazmat Telemetry
  getColdChainOverview: () => unwrap(api.get('/cold-chain/overview')),
  listColdChainZones: (warehouseId) =>
    unwrap(api.get('/cold-chain/zones', { params: warehouseId ? { warehouseId } : {} })),
  upsertColdChainZone: (payload) => unwrap(api.put('/cold-chain/zones', payload)),
  getColdChainZoneSummaries: () => unwrap(api.get('/cold-chain/zones/summaries')),
  listSensorReadings: (zoneRuleId) =>
    unwrap(api.get('/cold-chain/readings', { params: zoneRuleId ? { zoneRuleId } : {} })),
  ingestSensorReading: (payload) => unwrap(api.post('/cold-chain/readings', payload)),
  listThermalExcursions: (openOnly = false) =>
    unwrap(api.get('/cold-chain/excursions', { params: { openOnly } })),
  resolveThermalExcursion: (excursionId, payload) =>
    unwrap(api.patch(`/cold-chain/excursions/${excursionId}/resolve`, payload)),
  listHazmatPermits: (warehouseId) =>
    unwrap(api.get('/cold-chain/hazmat/permits', { params: warehouseId ? { warehouseId } : {} })),
  registerHazmatPermit: (payload) => unwrap(api.post('/cold-chain/hazmat/permits', payload)),
  checkHazmatCompatibility: (payload) =>
    unwrap(api.post('/cold-chain/hazmat/compatibility-check', payload)),

  // Slotting Optimization
  getSlottingOverview: (warehouseId) =>
    unwrap(api.get('/slotting/overview', { params: warehouseId ? { warehouseId } : {} })),
  listSlottingBins: (warehouseId) =>
    unwrap(api.get('/slotting/bins', { params: warehouseId ? { warehouseId } : {} })),
  upsertSlottingBin: (payload) => unwrap(api.put('/slotting/bins', payload)),
  listSlottingProfiles: (warehouseId) =>
    unwrap(api.get('/slotting/profiles', { params: warehouseId ? { warehouseId } : {} })),
  upsertSlottingProfile: (payload) => unwrap(api.put('/slotting/profiles', payload)),
  runSlottingOptimization: (payload) => unwrap(api.post('/slotting/optimize', payload)),
  listSlottingRecommendations: (warehouseId) =>
    unwrap(api.get('/slotting/recommendations', { params: warehouseId ? { warehouseId } : {} })),
  applySlottingRecommendation: (id) => unwrap(api.patch(`/slotting/recommendations/${id}/apply`)),
  rejectSlottingRecommendation: (id) => unwrap(api.patch(`/slotting/recommendations/${id}/reject`)),
  listVelocitySnapshots: (warehouseId) =>
    unwrap(api.get('/slotting/snapshots', { params: warehouseId ? { warehouseId } : {} })),

  // Cartonization & Freight Rating
  listCartons: () => unwrap(api.get('/freight-cartonization/cartons')),
  upsertCarton: (payload) => unwrap(api.put('/freight-cartonization/cartons', payload)),
  listCartonizationPlans: () => unwrap(api.get('/freight-cartonization/plans')),
  getCartonizationPlan: (planId) => unwrap(api.get(`/freight-cartonization/plans/${planId}`)),
  computeCartonizationPlan: (payload) =>
    unwrap(api.post('/freight-cartonization/plans/compute', payload)),
  listCarrierRateCards: () => unwrap(api.get('/freight-cartonization/rate-cards')),
  createCarrierRateCard: (payload) => unwrap(api.post('/freight-cartonization/rate-cards', payload)),
  rateShopPlan: (payload) => unwrap(api.post('/freight-cartonization/rate-shop', payload)),
  selectFreightQuote: (quoteId) => unwrap(api.patch(`/freight-cartonization/quotes/${quoteId}/select`)),

  // Reverse Logistics RMA Inspection
  getRmaOverview: () => unwrap(api.get('/rma-inspection/overview')),
  listRmaOrders: () => unwrap(api.get('/rma-inspection/orders')),
  getRmaOrder: (id) => unwrap(api.get(`/rma-inspection/orders/${id}`)),
  createRmaOrder: (payload) => unwrap(api.post('/rma-inspection/orders', payload)),
  gradeRmaItem: (id, payload) => unwrap(api.post(`/rma-inspection/orders/${id}/grade`, payload)),
  closeRmaOrder: (id) => unwrap(api.patch(`/rma-inspection/orders/${id}/close`)),
  listRefurbishments: () => unwrap(api.get('/rma-inspection/refurbishments')),
  completeRefurbishment: (workOrderId, payload) =>
    unwrap(api.patch(`/rma-inspection/refurbishments/${workOrderId}/complete`, payload)),
  listVendorClaims: () => unwrap(api.get('/rma-inspection/claims')),
  createVendorClaim: (payload) => unwrap(api.post('/rma-inspection/claims', payload)),
  settleVendorClaim: (claimId, payload) =>
    unwrap(api.patch(`/rma-inspection/claims/${claimId}/settle`, payload)),

  // Kitting & Value-Added Services (VAS)
  getKittingOverview: () => unwrap(api.get('/kitting/overview')),
  listBoms: () => unwrap(api.get('/kitting/boms')),
  getBomDetail: (bomId) => unwrap(api.get(`/kitting/boms/${bomId}`)),
  createBom: (payload) => unwrap(api.post('/kitting/boms', payload)),
  listKittingWorkOrders: () => unwrap(api.get('/kitting/work-orders')),
  createKittingWorkOrder: (payload) => unwrap(api.post('/kitting/work-orders', payload)),
  completeKittingWorkOrder: (workOrderId, payload) =>
    unwrap(api.patch(`/kitting/work-orders/${workOrderId}/complete`, payload)),
  listVasTasks: () => unwrap(api.get('/kitting/vas-tasks')),
  createVasTask: (payload) => unwrap(api.post('/kitting/vas-tasks', payload)),
  completeVasTask: (vasTaskId) => unwrap(api.patch(`/kitting/vas-tasks/${vasTaskId}/complete`)),

  // Executive Control Tower
  getControlTowerSnapshot: (warehouseId) =>
    unwrap(api.get('/control-tower/snapshot', { params: warehouseId ? { warehouseId } : {} })),
};
