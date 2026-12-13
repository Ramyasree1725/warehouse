# Enterprise WMS Architecture & API Extensions

This document summarizes the enterprise supply-chain, operational intelligence, compliance, billing, and traceability modules added to the Warehouse Management System.

## 1. Backend Module Overview (`com.wms`)

### Analytics Engines (`com.wms.analytics`)
- **`AbcAnalysisEngine`**: Aggregates inventory valuation per SKU across warehouses and assigns Pareto tiers (`CLASS_A` ≤ 80% cumulative value, `CLASS_B` 80–95%, `CLASS_C` remaining).
- **`ReplenishmentForecastEngine`**: Evaluates available-to-promise (ATP) against warehouse/SKU reorder policies to calculate Economic Order Quantity (EOQ), 95%-service-level safety stock, estimated days of cover, and stockout urgency (`STOCKOUT`, `CRITICAL`, `REORDER_NOW`, `HEALTHY`).
- **`WarehouseSlottingOptimizer`**: Calculates bin utilization percentages (`OVERFLOW_RISK`, `HIGH_DENSITY`, `OPTIMAL`, `UNDERUTILIZED`, `EMPTY`) and selects optimal target bins for incoming putaway tasks.
- **`SupplyChainKpiCalculator`**: Computes order fill rate, on-time dispatch rate, inventory turnover ratio, cycle count accuracy, dock completion rate, expiry aging buckets, and composite supplier scorecard tiers (`PLATINUM`, `GOLD`, `SILVER`, `BRONZE`).

### Operational Services (`com.wms.service`) & Controllers (`com.wms.controller`)
1. **Cycle Counting (`CycleCountController`, `/api/v1/cycle-counts`)**:
   - `GET /api/v1/cycle-counts` — List all cycle count plans.
   - `GET /api/v1/cycle-counts/{id}` — Inspect plan summary and count lines.
   - `POST /api/v1/cycle-counts` — Schedule a new physical cycle count (`SUPER_ADMIN`, `WAREHOUSE_MANAGER`, `INVENTORY_MANAGER`).
   - `POST /api/v1/cycle-counts/{id}/submit` — Record physical counts and calculate variance units/value.
   - `PATCH /api/v1/cycle-counts/{id}/reconcile` — Atomically adjust inventory ledger balances via `WmsCoreService.adjustStock`.
   - `PATCH /api/v1/cycle-counts/{id}/cancel` — Cancel an unreconciled count plan.

2. **Wave Picking & Directed Putaway (`WavePutawayController`, `/api/v1/waves`, `/api/v1/putaway`)**:
   - `GET /api/v1/waves`, `GET /api/v1/waves/{id}`, `POST /api/v1/waves`, `PATCH /api/v1/waves/{id}/release`, `POST /api/v1/waves/{id}/pick`.
   - `GET /api/v1/putaway`, `POST /api/v1/putaway` (auto-slots into least-loaded capacity-available bin when `targetBinId` is omitted), `PATCH /api/v1/putaway/{id}/complete`.

3. **Yard, Dock Doors & Carrier Manifests (`YardDockController`)**:
   - `GET /api/v1/dock-doors`, `POST /api/v1/dock-doors`.
   - `GET /api/v1/dock-appointments`, `POST /api/v1/dock-appointments` (enforces non-overlapping booking slots and inbound/outbound door compatibility), `PATCH /api/v1/dock-appointments/{id}/status`.
   - `GET /api/v1/manifests`, `POST /api/v1/manifests`, `PATCH /api/v1/manifests/{id}/dispatch`.

4. **Quality Holds, Reorder Policies, Alerts & Scorecards (`QualityAlertsController`)**:
   - `GET /api/v1/quality-holds`, `POST /api/v1/quality-holds` (reserves quarantined ATP), `PATCH /api/v1/quality-holds/{id}/resolve` (`RELEASED` or `SCRAPPED`).
   - `GET /api/v1/reorder-policies`, `PUT /api/v1/reorder-policies`.
   - `GET /api/v1/alerts`, `POST /api/v1/alerts/scan`, `PATCH /api/v1/alerts/{id}/acknowledge`, `PATCH /api/v1/alerts/{id}/resolve`.
   - `GET /api/v1/supplier-scorecards`, `POST /api/v1/supplier-scorecards/refresh`.

5. **3PL Storage Billing & Labor Productivity (`BillingAndLaborController`)**:
   - `GET /api/v1/billing/fee-policies`, `PUT /api/v1/billing/fee-policies`.
   - `GET /api/v1/billing/invoices`, `GET /api/v1/billing/invoices/{id}`, `POST /api/v1/billing/invoices`, `PATCH /api/v1/billing/invoices/{id}/pay`.
   - `GET /api/v1/labor/shifts`, `POST /api/v1/labor/shifts`, `GET /api/v1/labor/summary`.

6. **Shipment Tracking, Compliance & Automation (`AutomationAndTrackingController`)**:
   - `GET /api/v1/tracking/events`, `GET /api/v1/tracking/{trackingNumber}`, `POST /api/v1/tracking/events`.
   - `GET /api/v1/compliance/checklists`, `POST /api/v1/compliance/checklists`.
   - `GET /api/v1/automation/rules`, `PUT /api/v1/automation/rules`, `POST /api/v1/automation/rules/{id}/execute`.

7. **Lot Genealogy, Serial Units & Product Recalls (`LotTraceabilityController`)**:
   - `GET /api/v1/traceability/lots`, `GET /api/v1/traceability/lots/{lotNumber}`, `POST /api/v1/traceability/lots`.
   - `POST /api/v1/traceability/serials/allocate`.
   - `GET /api/v1/traceability/recalls`, `POST /api/v1/traceability/recalls`.

8. **Analytics Endpoints (`EnterpriseAnalyticsController`, `/api/v1/analytics`)**:
   - `GET /api/v1/analytics/abc`
   - `GET /api/v1/analytics/replenishment`
   - `GET /api/v1/analytics/bin-slotting`
   - `GET /api/v1/analytics/stock-aging`
   - `GET /api/v1/analytics/supply-chain-kpis`

## 2. Frontend Workspace Extensions (`frontend/src`)
- **API Client & Helpers**: `services/enterpriseApi.js`, `utils/wmsFormatters.js`, `utils/inventoryMath.js`, `hooks/useEnterpriseData.js`.
- **Workspace Tabs** (integrated into `pages/WmsWorkspace.jsx`):
  - `AnalyticsDashboardTab.jsx`
  - `CycleCountTab.jsx`
  - `WavePutawayTab.jsx`
  - `YardDockTab.jsx`
  - `QualityComplianceTab.jsx`
  - `LotTraceabilityTab.jsx`
  - `LaborBillingTab.jsx`
  - `ShipmentComplianceTab.jsx`

## 3. Verification Commands
Run from repository root in Windows `cmd`:
```bat
cd backend && mvn test
cd ..\frontend && npm test && npm run build
```
