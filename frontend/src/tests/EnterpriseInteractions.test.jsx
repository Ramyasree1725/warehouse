import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { AnalyticsDashboardTab } from '../components/AnalyticsDashboardTab';
import { CycleCountTab } from '../components/CycleCountTab';
import { QualityComplianceTab } from '../components/QualityComplianceTab';
import { enterpriseApi } from '../services/enterpriseApi';

describe('Enterprise WMS Interactive Flows', () => {
  it('filters ABC breakdown table by tier in AnalyticsDashboardTab', () => {
    render(
      <AnalyticsDashboardTab
        initialData={{
          abcReport: {
            totalEvaluatedSkus: 2,
            totalInventoryValue: 95000,
            classACount: 1,
            classBCount: 1,
            classCCount: 0,
            items: [
              {
                productId: 1,
                sku: 'SKU-ALPHA',
                productName: 'Alpha Unit',
                categoryName: 'Cat A',
                totalUnits: 10,
                inventoryValue: 80000,
                valueSharePercent: 84.2,
                cumulativeSharePercent: 84.2,
                classification: 'CLASS_A',
              },
              {
                productId: 2,
                sku: 'SKU-BETA',
                productName: 'Beta Unit',
                categoryName: 'Cat B',
                totalUnits: 30,
                inventoryValue: 15000,
                valueSharePercent: 15.8,
                cumulativeSharePercent: 100.0,
                classification: 'CLASS_B',
              },
            ],
          },
          replenishment: [],
          binSlotting: [],
          agingBuckets: [],
          kpis: {
            orderFillRatePercent: 100,
            onTimeDispatchPercent: 100,
            inventoryTurnoverRatio: 2.5,
            cycleAccuracyPercent: 100,
            dockUtilizationPercent: 50,
            totalQuarantinedValue: 0,
          },
        }}
      />
    );

    expect(screen.getByText('SKU-ALPHA')).toBeInTheDocument();
    expect(screen.getByText('SKU-BETA')).toBeInTheDocument();

    const filterSelect = screen.getByDisplayValue('All Tiers');
    fireEvent.change(filterSelect, { target: { value: 'CLASS_A' } });

    expect(screen.getByText('SKU-ALPHA')).toBeInTheDocument();
    expect(screen.queryByText('SKU-BETA')).not.toBeInTheDocument();
  });

  it('invokes cycle count creation and alert scan callbacks cleanly', async () => {
    const createSpy = vi.spyOn(enterpriseApi, 'createCycleCount').mockResolvedValue({
      id: 9,
      planCode: 'CC-9999',
      warehouseId: 1,
      status: 'PLANNED',
      countedLines: 0,
      totalLines: 1,
      totalVarianceUnits: 0,
      totalVarianceValue: 0,
    });
    vi.spyOn(enterpriseApi, 'listCycleCounts').mockResolvedValue([]);

    const toastSpy = vi.fn();
    render(
      <CycleCountTab
        warehouses={[{ id: 1, code: 'WH-HYD' }]}
        products={[{ id: 1, sku: 'WMS-SKU-0001' }]}
        initialPlans={[]}
        setToast={toastSpy}
      />
    );

    fireEvent.click(screen.getByRole('button', { name: /Create Count Plan/i }));
    await waitFor(() => expect(createSpy).toHaveBeenCalledTimes(1));

    const scanSpy = vi.spyOn(enterpriseApi, 'scanAlerts').mockResolvedValue([]);
    vi.spyOn(enterpriseApi, 'listQualityHolds').mockResolvedValue([]);
    vi.spyOn(enterpriseApi, 'listReorderPolicies').mockResolvedValue([]);
    vi.spyOn(enterpriseApi, 'listAlerts').mockResolvedValue([]);
    vi.spyOn(enterpriseApi, 'listSupplierScorecards').mockResolvedValue([]);

    render(
      <QualityComplianceTab
        warehouses={[{ id: 1, code: 'WH-HYD' }]}
        products={[{ id: 1, sku: 'WMS-SKU-0001' }]}
        initialHolds={[]}
        initialPolicies={[]}
        initialAlerts={[]}
        initialScorecards={[]}
        setToast={toastSpy}
      />
    );

    fireEvent.click(screen.getByRole('button', { name: /Run Threshold Scan/i }));
    await waitFor(() => expect(scanSpy).toHaveBeenCalledTimes(1));
    vi.restoreAllMocks();
  });
});
