import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { CartonizationFreightTab } from '../components/CartonizationFreightTab';
import { ColdChainMonitorTab } from '../components/ColdChainMonitorTab';
import { CrossDockTab } from '../components/CrossDockTab';
import { KittingVasTab } from '../components/KittingVasTab';
import { RmaInspectionTab } from '../components/RmaInspectionTab';
import { SlottingOptimizationTab } from '../components/SlottingOptimizationTab';
import {
  calculateBillableWeightKg,
  calculateDimensionalWeightKg,
  calculateEoqUnits,
  calculateMeanKineticTempCelsius,
  calculatePalletLayerFit,
  calculateReorderPoint,
  calculateSafetyStockUnits,
  classifyAbcVelocity,
  estimateFreightQuoteBreakdown,
  summarizeCrossDockSla,
} from '../utils/wmsLogisticsCalculators';

describe('WMS Logistics Calculator Utilities', () => {
  it('computes dimensional weight and billable weight accurately', () => {
    const dimWeight = calculateDimensionalWeightKg(50, 40, 30, 5000);
    expect(dimWeight).toBe(12);
    expect(calculateBillableWeightKg(8.5, dimWeight)).toBe(12);
    expect(calculateBillableWeightKg(15.25, dimWeight)).toBe(15.25);
  });

  it('handles invalid dimensions safely', () => {
    expect(calculateDimensionalWeightKg(0, 40, 30)).toBe(0);
    expect(calculateDimensionalWeightKg(-10, 40, 30)).toBe(0);
    expect(calculateDimensionalWeightKg(50, 40, 30, 0)).toBe(0);
  });

  it('computes EOQ, safety stock, and reorder point', () => {
    const eoq = calculateEoqUnits(12000, 150, 12);
    expect(eoq).toBe(548);

    const safety = calculateSafetyStockUnits(30, 7, 20, 4);
    expect(safety).toBe(130);

    const rop = calculateReorderPoint(20, 4, safety);
    expect(rop).toBe(210);
  });

  it('computes Mean Kinetic Temperature higher than arithmetic average during spikes', () => {
    const mkt = calculateMeanKineticTempCelsius([2.0, 2.0, 2.0, 14.0]);
    expect(mkt).toBeGreaterThan(5.0);
    expect(calculateMeanKineticTempCelsius([])).toBe(0);
  });

  it('classifies ABC velocity segments in descending pick hit order', () => {
    const classified = classifyAbcVelocity([
      { sku: 'SLOW-1', dailyPickHits: 5 },
      { sku: 'FAST-1', dailyPickHits: 70 },
      { sku: 'MED-1', dailyPickHits: 25 },
    ]);
    expect(classified[0].sku).toBe('FAST-1');
    expect(classified[0].abcClass).toBe('A');
    expect(classified[2].sku).toBe('SLOW-1');
    expect(classified[2].abcClass).toBe('C');
  });

  it('calculates freight quote breakdown including fuel surcharge', () => {
    const quote = estimateFreightQuoteBreakdown({
      baseChargeInr: 200,
      perKgRateInr: 40,
      billableWeightKg: 10,
      fuelSurchargePct: 12.5,
    });
    expect(quote.baseFreightInr).toBe(600);
    expect(quote.fuelSurchargeInr).toBe(75);
    expect(quote.totalFreightInr).toBe(675);
  });

  it('optimizes pallet layer orientation for 90-degree rotation', () => {
    const fit = calculatePalletLayerFit({
      palletLengthCm: 120,
      palletWidthCm: 100,
      caseLengthCm: 50,
      caseWidthCm: 40,
    });
    expect(fit.casesPerLayer).toBe(6);
    expect(fit.orientation).toBe('ROTATED_90');
  });

  it('summarizes cross-dock SLA turnaround metrics', () => {
    const sla = summarizeCrossDockSla([
      {
        actualArrivalAt: '2026-12-10T08:00:00Z',
        dispatchedAt: '2026-12-10T09:00:00Z',
        targetDispatchAt: '2026-12-10T10:00:00Z',
      },
      {
        actualArrivalAt: '2026-12-10T08:00:00Z',
        dispatchedAt: '2026-12-10T11:00:00Z',
        targetDispatchAt: '2026-12-10T10:00:00Z',
      },
    ]);
    expect(sla.completedCount).toBe(2);
    expect(sla.onTimeCount).toBe(1);
    expect(sla.slaPercent).toBe(50);
    expect(sla.avgMinutes).toBe(120);
  });
});

describe('Extended Enterprise WMS Tab Components', () => {
  it('renders CrossDockTab with staging lanes and cross-dock orders', () => {
    render(
      <CrossDockTab
        warehouses={[{ id: 1, code: 'WH-HYD' }]}
        products={[{ id: 10, sku: 'SKU-10', name: 'Barcode Scanner' }]}
        initialSummary={{
          activeOrders: 3,
          availableLanes: 5,
          averageTurnaroundMinutes: 38.5,
          slaCompliancePercent: 96.4,
        }}
        initialLanes={[
          {
            id: 1,
            laneCode: 'CD-LANE-01',
            zoneCode: 'FLOW-Z1',
            laneType: 'FLOW_THROUGH_DIRECT',
            status: 'AVAILABLE',
            occupiedPallets: 0,
            maxPalletCapacity: 24,
            currentWeightKg: 0,
            maxWeightKg: 18000,
            supportsColdChain: true,
          },
        ]}
        initialOrders={[
          {
            id: 101,
            orderCode: 'CD-7001',
            inboundReference: 'ASN-8801',
            outboundReference: 'LOAD-5501',
            priority: 'EXPEDITED',
            status: 'STAGING_ASSIGNED',
            inboundDoorCode: 'IN-1',
            outboundDoorCode: 'OUT-4',
            targetDispatchAt: '2026-12-20T12:00:00',
          },
        ]}
      />
    );

    expect(screen.getByText('CD-LANE-01')).toBeInTheDocument();
    expect(screen.getByText('CD-7001')).toBeInTheDocument();
    expect(screen.getByText('96.4%')).toBeInTheDocument();
  });

  it('renders ColdChainMonitorTab with excursions and hazmat permits', () => {
    render(
      <ColdChainMonitorTab
        warehouses={[{ id: 1, code: 'WH-HYD' }]}
        initialOverview={{
          monitoredZones: 2,
          openExcursions: 1,
          overallCompliancePercent: 94.2,
          activeHazmatPermits: 1,
        }}
        initialZones={[
          {
            id: 1,
            zoneCode: 'PHARMA-COLD-01',
            minTempCelsius: 2,
            maxTempCelsius: 8,
          },
        ]}
        initialReadings={[
          { id: 1, zoneCode: 'PHARMA-COLD-01', temperatureCelsius: 5.1, humidityPct: 45 },
        ]}
        initialExcursions={[
          {
            id: 5,
            excursionCode: 'EXC-3001',
            zoneCode: 'PHARMA-COLD-01',
            severity: 'MAJOR_BREACH',
            state: 'OPEN',
            peakTempCelsius: 10.4,
            durationMinutes: 12,
            detectedAt: '2026-12-12T10:00:00',
          },
        ]}
        initialPermits={[
          {
            id: 9,
            permitNumber: 'HZM-2026-881',
            zoneCode: 'HAZ-BAY-A',
            hazmatClass: 'CLASS_9_LITHIUM_BATTERIES',
            unNumber: 'UN3480',
            currentStoredKg: 400,
            maxAuthorizedKg: 5000,
            validUntil: '2027-12-31',
            complianceState: 'ACTIVE',
          },
        ]}
      />
    );

    expect(screen.getByText('EXC-3001')).toBeInTheDocument();
    expect(screen.getByText('HZM-2026-881')).toBeInTheDocument();
    expect(screen.getByText('94.2%')).toBeInTheDocument();
  });

  it('renders SlottingOptimizationTab with ABC recommendations and profiles', () => {
    render(
      <SlottingOptimizationTab
        warehouses={[{ id: 1, code: 'WH-HYD' }]}
        products={[{ id: 10, sku: 'SKU-FAST-100', name: 'Scanner' }]}
        initialOverview={{
          totalBins: 24,
          goldenZoneACoveragePercent: 78.5,
          pendingRecommendations: 1,
          projectedDailyWalkSavingsMeters: 840,
          abcXyzMatrixCounts: { AX: 8, BY: 6 },
        }}
        initialBins={[]}
        initialProfiles={[
          {
            id: 1,
            sku: 'SKU-FAST-100',
            currentBinCode: 'R-09-HB-14',
            abcClass: 'A_FAST_MOVER',
            xyzClass: 'X_UNIFORM_DEMAND',
            dailyPickHits: 42,
            unitWeightKg: 1.4,
          },
        ]}
        initialRecommendations={[
          {
            id: 10,
            recommendationCode: 'SLOT-6001',
            sku: 'SKU-FAST-100',
            fromBinCode: 'R-09-HB-14',
            recommendedBinCode: 'A-01-GZ-01',
            estimatedDailyMetersSaved: 840,
            status: 'PROPOSED',
            rationale: 'Move high-velocity SKU to golden zone',
          },
        ]}
      />
    );

    expect(screen.getByText('SLOT-6001')).toBeInTheDocument();
    expect(screen.getByText('A-01-GZ-01')).toBeInTheDocument();
    expect(screen.getByText('78.5%')).toBeInTheDocument();
  });

  it('renders CartonizationFreightTab with computed packing plans', () => {
    render(
      <CartonizationFreightTab
        warehouses={[{ id: 1, code: 'WH-HYD' }]}
        products={[{ id: 1, sku: 'SKU-ELX-101', name: 'Router' }]}
        initialCartons={[{ id: 1, cartonCode: 'BOX-MED-40' }]}
        initialRateCards={[{ id: 1, carrierCode: 'BDART' }]}
        initialPlans={[
          {
            id: 44,
            planCode: 'PACK-8001',
            orderReference: 'SO-PACK-901',
            totalBoxes: 2,
            totalUnits: 12,
            totalGrossWeightKg: 15.3,
            totalDimWeightKg: 18.9,
            billableWeightKg: 18.9,
            averageFillPct: 81.4,
            packagingMaterialCostInr: 84,
            status: 'COMPUTED',
          },
        ]}
      />
    );

    expect(screen.getByText('PACK-8001')).toBeInTheDocument();
    expect(screen.getByText('81.4%')).toBeInTheDocument();
  });

  it('renders RmaInspectionTab and KittingVasTab cleanly', () => {
    render(
      <RmaInspectionTab
        warehouses={[{ id: 1, code: 'WH-HYD' }]}
        products={[{ id: 1, sku: 'SKU-1', name: 'Printer' }]}
        suppliers={[{ id: 1, name: 'Zenith Supply' }]}
        initialOverview={{
          totalRmaOrders: 4,
          openRefurbishments: 1,
          totalRecoveryValueInr: 22500,
          totalApprovedVendorCreditsInr: 6500,
        }}
        initialOrders={[
          {
            id: 1,
            rmaCode: 'RMA-4001',
            customerReference: 'Apex Retail',
            status: 'IN_INSPECTION',
            totalUnitsInspected: 1,
            totalUnitsExpected: 3,
            totalRecoveryValueInr: 1500,
            createdAt: '2026-12-12T09:00:00',
          },
        ]}
        initialRefurbishments={[
          {
            id: 1,
            workOrderCode: 'RFB-6001',
            sku: 'SKU-1',
            quantity: 2,
            status: 'OPEN',
          },
        ]}
        initialClaims={[
          {
            id: 1,
            claimCode: 'CLM-8001',
            claimedAmountInr: 4000,
            approvedAmountInr: 0,
            status: 'SUBMITTED_TO_VENDOR',
          },
        ]}
      />
    );

    expect(screen.getByText('RMA-4001')).toBeInTheDocument();
    expect(screen.getByText('RFB-6001')).toBeInTheDocument();
    expect(screen.getByText('CLM-8001')).toBeInTheDocument();

    render(
      <KittingVasTab
        warehouses={[{ id: 1, code: 'WH-HYD' }]}
        products={[{ id: 1, sku: 'KIT-001', name: 'Bundle' }]}
        initialOverview={{
          activeBoms: 2,
          openWorkOrders: 1,
          pendingVasTasks: 1,
          totalVasRevenueInr: 4800,
        }}
        initialBoms={[{ id: 1, bomCode: 'BOM-KIT-100', kitSku: 'KIT-001' }]}
        initialWorkOrders={[
          {
            id: 1,
            workOrderCode: 'KIT-5001',
            kitSku: 'KIT-001',
            orderType: 'BUILD_TO_STOCK_KIT',
            stationCode: 'KIT-CELL-02',
            targetKitQty: 10,
            completedKitQty: 0,
            totalAssemblyCostInr: 550,
            status: 'COMPONENTS_ALLOCATED',
          },
        ]}
        initialVasTasks={[
          {
            id: 1,
            vasCode: 'VAS-3001',
            referenceOrder: 'SO-RETAIL-772',
            serviceType: 'RETAIL_BARCODE_LABELING',
            unitsToProcess: 60,
            totalFeeInr: 720,
            status: 'QUEUED',
            createdAt: '2026-12-12T08:00:00',
          },
        ]}
      />
    );

    expect(screen.getByText('KIT-5001')).toBeInTheDocument();
    expect(screen.getByText('VAS-3001')).toBeInTheDocument();
  });
});
