import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { ControlTowerTab } from '../components/ControlTowerTab';
import {
  buildCsvDocument,
  formatCurrencyInr,
  formatDateTime,
  formatInteger,
  formatPercent,
  getStatusBadgeStyle,
} from '../utils/wmsFormatters';

describe('ControlTowerTab & WMS Formatters', () => {
  it('renders executive health score and navigates to subsystem tabs', () => {
    const onNavigateTab = vi.fn();
    render(
      <ControlTowerTab
        warehouses={[{ id: 1, code: 'WH-HYD', name: 'Hyderabad DC' }]}
        onNavigateTab={onNavigateTab}
        initialSnapshot={{
          compositeOperationalHealthScore: 93.4,
          healthBand: 'OPTIMAL',
          crossDock: {
            activeOrders: 4,
            availableLanes: 8,
            averageTurnaroundMinutes: 36.2,
            slaCompliancePercent: 97.5,
          },
          coldChain: {
            monitoredZones: 3,
            openExcursions: 0,
            activeHazmatPermits: 2,
            overallCompliancePercent: 99.1,
          },
          slotting: {
            totalBins: 40,
            totalProfiles: 80,
            pendingRecommendations: 5,
            projectedDailyWalkSavingsMeters: 640,
            goldenZoneACoveragePercent: 88.0,
          },
          freightAndPackaging: {
            totalCartonizationPlans: 14,
            averageVolumeFillPct: 82.5,
            totalQuotesGenerated: 42,
            awardedFreightSpendInr: 18450,
          },
          rmaReverseLogistics: {
            totalRmaOrders: 7,
            openRefurbishments: 2,
            totalRecoveryValueInr: 34200,
            totalApprovedVendorCreditsInr: 9500,
          },
          kittingAndVas: {
            activeBoms: 5,
            openWorkOrders: 3,
            pendingVasTasks: 4,
            totalVasRevenueInr: 12300,
          },
        }}
      />
    );

    expect(screen.getByText('93.4%')).toBeInTheDocument();
    expect(screen.getByText('OPTIMAL')).toBeInTheDocument();

    fireEvent.click(screen.getByText('Open Cross-Docking'));
    expect(onNavigateTab).toHaveBeenCalledWith('cross-dock');

    fireEvent.click(screen.getByText('Open Telemetry'));
    expect(onNavigateTab).toHaveBeenCalledWith('cold-chain');

    fireEvent.click(screen.getByText('Open Slotting'));
    expect(onNavigateTab).toHaveBeenCalledWith('slotting');

    fireEvent.click(screen.getByText('Open Freight Rating'));
    expect(onNavigateTab).toHaveBeenCalledWith('cartonization');

    fireEvent.click(screen.getByText('Open RMA Triage'));
    expect(onNavigateTab).toHaveBeenCalledWith('rma-inspection');

    fireEvent.click(screen.getByText('Open Kitting & VAS'));
    expect(onNavigateTab).toHaveBeenCalledWith('kitting-vas');
  });

  it('formats currency, integers, percentages, dates, and CSV documents cleanly', () => {
    expect(formatCurrencyInr(1250.5)).toContain('1,250.50');
    expect(formatCurrencyInr('invalid')).toBe('₹0.00');
    expect(formatInteger(10450)).toContain('10,450');
    expect(formatPercent(94.36, 1)).toBe('94.4%');
    expect(formatDateTime(null)).toBe('-');
    expect(getStatusBadgeStyle('OPTIMAL').color).toBe('#6ee7b7');
    expect(getStatusBadgeStyle('UNKNOWN_STATE').background).toBe('#1e293b');

    const csv = buildCsvDocument(['SKU', 'Notes'], [['SKU-1', 'Line, "quoted"']]);
    expect(csv).toContain('SKU,Notes');
    expect(csv).toContain('"Line, ""quoted"""');
  });
});
