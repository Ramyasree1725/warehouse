import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { AnalyticsDashboardTab } from '../components/AnalyticsDashboardTab';
import { CycleCountTab } from '../components/CycleCountTab';
import { LaborBillingTab } from '../components/LaborBillingTab';
import { LotTraceabilityTab } from '../components/LotTraceabilityTab';
import { QualityComplianceTab } from '../components/QualityComplianceTab';
import { ShipmentComplianceTab } from '../components/ShipmentComplianceTab';
import { WavePutawayTab } from '../components/WavePutawayTab';
import { YardDockTab } from '../components/YardDockTab';

const MOCK_WAREHOUSES = [{ id: 1, code: 'WH-HYD', name: 'Hyderabad Central Hub' }];
const MOCK_PRODUCTS = [{ id: 1, sku: 'WMS-SKU-0001', name: 'Bosch Unit #1' }];

describe('Enterprise WMS Workspace Tabs', () => {
  it('renders AnalyticsDashboardTab with KPIs and replenishment rows', () => {
    render(
      <AnalyticsDashboardTab
        initialData={{
          abcReport: {
            totalEvaluatedSkus: 1,
            totalInventoryValue: 50000,
            classACount: 1,
            classBCount: 0,
            classCCount: 0,
            items: [
              {
                productId: 1,
                sku: 'WMS-SKU-0001',
                productName: 'Bosch Unit #1',
                categoryName: 'Sensors',
                totalUnits: 100,
                inventoryValue: 50000,
                valueSharePercent: 100,
                cumulativeSharePercent: 100,
                classification: 'CLASS_A',
              },
            ],
          },
          replenishment: [
            {
              warehouseId: 1,
              warehouseCode: 'WH-HYD',
              productId: 1,
              sku: 'WMS-SKU-0001',
              productName: 'Bosch Unit #1',
              availableToPromise: 5,
              reorderPoint: 20,
              safetyStock: 10,
              economicOrderQty: 40,
              suggestedOrderQty: 40,
              estimatedDaysOfCover: 2.0,
              urgency: 'CRITICAL',
            },
          ],
          binSlotting: [
            {
              warehouseId: 1,
              warehouseCode: 'WH-HYD',
              binCode: 'WH-HYD-Z1-B01',
              maxCapacity: 500,
              currentUnits: 120,
              utilizationPercent: 24,
              loadStatus: 'OPTIMAL',
            },
          ],
          agingBuckets: [
            { bucketLabel: '90+ Days / Non-Perishable', skuCount: 1, totalUnits: 100, valuation: 50000 },
          ],
          kpis: {
            orderFillRatePercent: 98.5,
            onTimeDispatchPercent: 97.0,
            inventoryTurnoverRatio: 4.2,
            cycleAccuracyPercent: 99.1,
            dockUtilizationPercent: 85.0,
            totalQuarantinedValue: 0,
          },
        }}
      />
    );
    expect(screen.getByText(/Supply Chain & Inventory Intelligence/i)).toBeInTheDocument();
    expect(screen.getByText('98.5%')).toBeInTheDocument();
    expect(screen.getByText('CRITICAL')).toBeInTheDocument();
  });

  it('renders CycleCountTab and WavePutawayTab with mock operational rows', () => {
    render(
      <CycleCountTab
        warehouses={MOCK_WAREHOUSES}
        products={MOCK_PRODUCTS}
        initialPlans={[
          {
            id: 1,
            planCode: 'CC-1001',
            warehouseId: 1,
            zoneCode: 'Z-1',
            assignedCounter: 'staff@wms.demo',
            countedLines: 1,
            totalLines: 1,
            totalVarianceUnits: 0,
            totalVarianceValue: 0,
            status: 'PENDING_APPROVAL',
          },
        ]}
      />
    );
    expect(screen.getByText('CC-1001')).toBeInTheDocument();

    render(
      <WavePutawayTab
        warehouses={MOCK_WAREHOUSES}
        products={MOCK_PRODUCTS}
        salesOrders={[{ id: 1, orderNumber: 'SO-100', warehouseId: 1, status: 'CONFIRMED' }]}
        initialWaves={[{ id: 1, waveCode: 'WAVE-2001', warehouseId: 1, priorityLevel: 'HIGH', totalOrders: 1, pickedUnits: 0, totalUnits: 10, status: 'DRAFT' }]}
        initialPutaway={[{ id: 1, taskCode: 'PUT-3001', warehouseId: 1, targetBinCode: 'WH-HYD-Z1-B01', quantity: 20, sourceReference: 'GRN-1', status: 'PENDING' }]}
      />
    );
    expect(screen.getByText('WAVE-2001')).toBeInTheDocument();
    expect(screen.getByText('PUT-3001')).toBeInTheDocument();
  });

  it('renders YardDockTab, QualityComplianceTab, LotTraceabilityTab, LaborBillingTab, and ShipmentComplianceTab', () => {
    render(
      <YardDockTab
        warehouses={MOCK_WAREHOUSES}
        initialDoors={[{ id: 1, doorCode: 'DOCK-A1', doorType: 'BOTH' }]}
        initialAppointments={[{ id: 1, appointmentCode: 'DOCK-4001', dockDoorId: 1, direction: 'INBOUND', carrierName: 'BlueDart', trailerNumber: 'TRL-1', windowStart: '2026-12-20T09:00:00', windowEnd: '2026-12-20T10:00:00', status: 'SCHEDULED' }]}
        initialManifests={[{ id: 1, manifestNumber: 'MAN-5001', carrierName: 'BlueDart', vehicleNumber: 'TS09AB1234', shipmentCount: 4, totalWeightKg: 120, status: 'OPEN' }]}
      />
    );
    expect(screen.getByText('DOCK-4001')).toBeInTheDocument();
    expect(screen.getByText('MAN-5001')).toBeInTheDocument();

    render(
      <QualityComplianceTab
        warehouses={MOCK_WAREHOUSES}
        products={MOCK_PRODUCTS}
        initialHolds={[{ id: 1, holdCode: 'QA-6001', quantity: 5, reason: 'Seal check', status: 'QUARANTINED' }]}
        initialPolicies={[{ id: 1, warehouseId: 1, productId: 1, safetyStock: 10, reorderPoint: 20, maxStockLevel: 200, leadTimeDays: 5 }]}
        initialAlerts={[{ id: 1, severity: 'WARNING', category: 'LOW_STOCK', title: 'Low Stock Alert', message: 'Below threshold', acknowledged: false, resolved: false }]}
        initialScorecards={[{ id: 1, supplierId: 1, supplierName: 'Global Supply Partner 1', totalOrders: 3, onTimeRate: 96, qualityAcceptanceRate: 99, fillRate: 95, compositeScore: 96.8, tier: 'PLATINUM' }]}
      />
    );
    expect(screen.getByText('QA-6001')).toBeInTheDocument();
    expect(screen.getByText('PLATINUM')).toBeInTheDocument();

    render(
      <LotTraceabilityTab
        warehouses={MOCK_WAREHOUSES}
        products={MOCK_PRODUCTS}
        initialLots={[{ id: 1, lotNumber: 'LOT-2026-A1', warehouseId: 1, productId: 1, receivedQty: 10, remainingQty: 10, status: 'ACTIVE' }]}
        initialRecalls={[{ id: 1, recallCode: 'RCL-11001', lotNumber: 'LOT-2026-A1', severity: 'HIGH', affectedUnits: 10, reason: 'Batch check', status: 'OPEN' }]}
      />
    );
    expect(screen.getByText('RCL-11001')).toBeInTheDocument();

    render(
      <LaborBillingTab
        warehouses={MOCK_WAREHOUSES}
        initialPolicies={[{ id: 1, warehouseId: 1 }]}
        initialInvoices={[{ id: 1, invoiceNumber: 'INV-8001', warehouseId: 1, periodStart: '2026-12-01', periodEnd: '2026-12-10', billableUnits: 100, storageSubtotal: 500, handlingSubtotal: 100, taxAmount: 108, totalAmount: 708, status: 'ISSUED' }]}
        initialShifts={[{ id: 1, shiftCode: 'SHF-9001', staffEmail: 'staff@wms.demo', taskArea: 'PICKING', hoursWorked: 8, unitsProcessed: 240, unitsPerHour: 30, errorCount: 0 }]}
        initialLaborSummary={{ totalShifts: 1, totalUnitsProcessed: 240, avgUnitsPerHour: 30 }}
      />
    );
    expect(screen.getByText('INV-8001')).toBeInTheDocument();
    expect(screen.getByText('SHF-9001')).toBeInTheDocument();

    render(
      <ShipmentComplianceTab
        warehouses={MOCK_WAREHOUSES}
        initialEvents={[{ id: 1, trackingNumber: 'TRK-10001', milestone: 'HUB_SCAN', facilityLocation: 'Hyderabad Hub', remarks: 'Departed', occurredAt: '2026-12-13T10:00:00' }]}
        initialChecklists={[{ id: 1, checklistCode: 'COMP-10001', auditDomain: 'SAFETY', title: 'Safety Audit', scorePercent: 95, passed: true }]}
        initialRules={[{ id: 1, ruleCode: 'RULE-1', name: 'Auto Alert', triggerEvent: 'STOCK_ADJUSTED', executionCount: 2 }]}
      />
    );
    expect(screen.getByText('TRK-10001')).toBeInTheDocument();
    expect(screen.getByText('COMP-10001')).toBeInTheDocument();
  });
});
