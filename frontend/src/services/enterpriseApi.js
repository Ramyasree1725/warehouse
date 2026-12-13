import { api } from './api';

const unwrap = (promise) => promise.then((res) => res.data.data);

export const enterpriseApi = {
  // Analytics
  getAbcReport: () => unwrap(api.get('/analytics/abc')),
  getReplenishment: () => unwrap(api.get('/analytics/replenishment')),
  getBinSlotting: () => unwrap(api.get('/analytics/bin-slotting')),
  getStockAging: () => unwrap(api.get('/analytics/stock-aging')),
  getSupplyChainKpis: () => unwrap(api.get('/analytics/supply-chain-kpis')),

  // Cycle Counts
  listCycleCounts: () => unwrap(api.get('/cycle-counts')),
  getCycleCount: (id) => unwrap(api.get(`/cycle-counts/${id}`)),
  createCycleCount: (payload) => unwrap(api.post('/cycle-counts', payload)),
  submitCycleCount: (id, payload) => unwrap(api.post(`/cycle-counts/${id}/submit`, payload)),
  reconcileCycleCount: (id) => unwrap(api.patch(`/cycle-counts/${id}/reconcile`)),
  cancelCycleCount: (id) => unwrap(api.patch(`/cycle-counts/${id}/cancel`)),

  // Wave Picking & Directed Putaway
  listWaves: () => unwrap(api.get('/waves')),
  getWave: (id) => unwrap(api.get(`/waves/${id}`)),
  createWave: (payload) => unwrap(api.post('/waves', payload)),
  releaseWave: (id) => unwrap(api.patch(`/waves/${id}/release`)),
  confirmPickLine: (waveId, payload) => unwrap(api.post(`/waves/${waveId}/pick`, payload)),

  listPutawayTasks: () => unwrap(api.get('/putaway')),
  createPutawayTask: (payload) => unwrap(api.post('/putaway', payload)),
  completePutawayTask: (id) => unwrap(api.patch(`/putaway/${id}/complete`)),

  // Yard, Dock Doors & Carrier Manifests
  listDockDoors: () => unwrap(api.get('/dock-doors')),
  createDockDoor: (payload) => unwrap(api.post('/dock-doors', payload)),
  listDockAppointments: () => unwrap(api.get('/dock-appointments')),
  scheduleDockAppointment: (payload) => unwrap(api.post('/dock-appointments', payload)),
  updateDockAppointmentStatus: (id, status) =>
    unwrap(api.patch(`/dock-appointments/${id}/status`, null, { params: { status } })),

  listManifests: () => unwrap(api.get('/manifests')),
  createManifest: (payload) => unwrap(api.post('/manifests', payload)),
  dispatchManifest: (id) => unwrap(api.patch(`/manifests/${id}/dispatch`)),

  // Quality Holds, Reorder Policies, Operational Alerts & Supplier Scorecards
  listQualityHolds: () => unwrap(api.get('/quality-holds')),
  createQualityHold: (payload) => unwrap(api.post('/quality-holds', payload)),
  resolveQualityHold: (id, payload) => unwrap(api.patch(`/quality-holds/${id}/resolve`, payload)),

  listReorderPolicies: () => unwrap(api.get('/reorder-policies')),
  upsertReorderPolicy: (payload) => unwrap(api.put('/reorder-policies', payload)),

  listAlerts: (unresolvedOnly = false) =>
    unwrap(api.get('/alerts', { params: { unresolvedOnly } })),
  scanAlerts: () => unwrap(api.post('/alerts/scan')),
  acknowledgeAlert: (id) => unwrap(api.patch(`/alerts/${id}/acknowledge`)),
  resolveAlert: (id) => unwrap(api.patch(`/alerts/${id}/resolve`)),

  listSupplierScorecards: () => unwrap(api.get('/supplier-scorecards')),
  refreshSupplierScorecards: () => unwrap(api.post('/supplier-scorecards/refresh')),

  // 3PL Billing & Labor Productivity
  listFeePolicies: () => unwrap(api.get('/billing/fee-policies')),
  upsertFeePolicy: (payload) => unwrap(api.put('/billing/fee-policies', payload)),
  listInvoices: () => unwrap(api.get('/billing/invoices')),
  getInvoice: (id) => unwrap(api.get(`/billing/invoices/${id}`)),
  generateInvoice: (payload) => unwrap(api.post('/billing/invoices', payload)),
  markInvoicePaid: (id) => unwrap(api.patch(`/billing/invoices/${id}/pay`)),
  listLaborShifts: () => unwrap(api.get('/labor/shifts')),
  logLaborShift: (payload) => unwrap(api.post('/labor/shifts', payload)),
  getLaborSummary: () => unwrap(api.get('/labor/summary')),

  // Shipment Tracking, Compliance Checklists & Automation Rules
  listTrackingEvents: () => unwrap(api.get('/tracking/events')),
  getTrackingTimeline: (trackingNumber) => unwrap(api.get(`/tracking/${encodeURIComponent(trackingNumber)}`)),
  recordTrackingEvent: (payload) => unwrap(api.post('/tracking/events', payload)),
  listChecklists: () => unwrap(api.get('/compliance/checklists')),
  createChecklist: (payload) => unwrap(api.post('/compliance/checklists', payload)),
  listAutomationRules: () => unwrap(api.get('/automation/rules')),
  upsertAutomationRule: (payload) => unwrap(api.put('/automation/rules', payload)),
  executeAutomationRule: (id) => unwrap(api.post(`/automation/rules/${id}/execute`)),

  // Lot & Serial Traceability + Recalls
  listLots: () => unwrap(api.get('/traceability/lots')),
  traceLot: (lotNumber) => unwrap(api.get(`/traceability/lots/${encodeURIComponent(lotNumber)}`)),
  registerLot: (payload) => unwrap(api.post('/traceability/lots', payload)),
  allocateSerial: (payload) => unwrap(api.post('/traceability/serials/allocate', payload)),
  listRecalls: () => unwrap(api.get('/traceability/recalls')),
  issueRecall: (payload) => unwrap(api.post('/traceability/recalls', payload)),
};
