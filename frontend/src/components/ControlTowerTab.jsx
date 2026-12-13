import { Activity, ArrowRightLeft, Box, ClipboardCheck, Compass, Hammer, RefreshCw, Thermometer } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { extendedWmsApi } from '../services/extendedWmsApi';
import { formatCurrencyInr, formatPercent, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function ControlTowerTab({
  warehouses = [],
  initialSnapshot = null,
  onNavigateTab,
  setToast,
}) {
  const [warehouseId, setWarehouseId] = useState('');
  const [snapshot, setSnapshot] = useState(initialSnapshot);
  const [busy, setBusy] = useState(false);

  const loadSnapshot = async (selectedWhId = warehouseId) => {
    setBusy(true);
    try {
      const data = await extendedWmsApi.getControlTowerSnapshot(selectedWhId || undefined);
      setSnapshot(data || null);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load executive control tower snapshot');
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    if (!initialSnapshot) {
      loadSnapshot('');
    }
  }, []);

  const cd = snapshot?.crossDock || {};
  const cc = snapshot?.coldChain || {};
  const sl = snapshot?.slotting || {};
  const fp = snapshot?.freightAndPackaging || {};
  const rma = snapshot?.rmaReverseLogistics || {};
  const kit = snapshot?.kittingAndVas || {};

  const scoreChartData = [
    { pillar: 'Cross-Dock SLA', score: Number(cd.slaCompliancePercent ?? 100) },
    { pillar: 'Cold-Chain', score: Number(cc.overallCompliancePercent ?? 100) },
    { pillar: 'Golden Slotting', score: Number(sl.goldenZoneACoveragePercent ?? 0) },
    { pillar: 'Carton Fill', score: Number(fp.averageVolumeFillPct ?? 0) },
  ];

  const handleWarehouseChange = (e) => {
    const val = e.target.value;
    setWarehouseId(val);
    loadSnapshot(val);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="panel" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Executive Operational Health Score</div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginTop: 4 }}>
            <span style={{ fontSize: 32, fontWeight: 800, color: '#38bdf8' }}>
              {snapshot?.compositeOperationalHealthScore ?? '--'}%
            </span>
            {snapshot?.healthBand && (
              <span className="badge" style={getStatusBadgeStyle(snapshot.healthBand)}>
                {snapshot.healthBand}
              </span>
            )}
          </div>
        </div>

        <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
          <select value={warehouseId} onChange={handleWarehouseChange}>
            <option value="">All Warehouses</option>
            {warehouses.map((w) => (
              <option key={w.id} value={w.id}>{w.code} - {w.name}</option>
            ))}
          </select>
          <button type="button" onClick={() => loadSnapshot(warehouseId)} disabled={busy} style={{ display: 'inline-flex', gap: 6, alignItems: 'center' }}>
            <RefreshCw size={14} /> Refresh Tower
          </button>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: 14 }}>
        <div className="panel">
          <h4 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <ArrowRightLeft size={16} color="#34d399" /> Cross-Docking Flow
          </h4>
          <div>Active Orders: <strong>{cd.activeOrders ?? 0}</strong></div>
          <div>Available Lanes: <strong>{cd.availableLanes ?? 0}</strong></div>
          <div>Avg Turnaround: <strong>{cd.averageTurnaroundMinutes ?? 0} min</strong></div>
          <div>SLA Compliance: <strong>{formatPercent(cd.slaCompliancePercent ?? 100)}</strong></div>
          {onNavigateTab && (
            <button type="button" onClick={() => onNavigateTab('cross-dock')} style={{ marginTop: 10 }}>
              Open Cross-Docking
            </button>
          )}
        </div>

        <div className="panel">
          <h4 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Thermometer size={16} color="#38bdf8" /> Cold-Chain & Hazmat
          </h4>
          <div>Monitored Zones: <strong>{cc.monitoredZones ?? 0}</strong></div>
          <div>Open Excursions: <strong>{cc.openExcursions ?? 0}</strong></div>
          <div>Active Hazmat Permits: <strong>{cc.activeHazmatPermits ?? 0}</strong></div>
          <div>Compliance: <strong>{formatPercent(cc.overallCompliancePercent ?? 100)}</strong></div>
          {onNavigateTab && (
            <button type="button" onClick={() => onNavigateTab('cold-chain')} style={{ marginTop: 10 }}>
              Open Telemetry
            </button>
          )}
        </div>

        <div className="panel">
          <h4 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Compass size={16} color="#60a5fa" /> Slotting Optimizer
          </h4>
          <div>Configured Bins: <strong>{sl.totalBins ?? 0}</strong></div>
          <div>SKU Profiles: <strong>{sl.totalProfiles ?? 0}</strong></div>
          <div>Pending Moves: <strong>{sl.pendingRecommendations ?? 0}</strong></div>
          <div>Projected Walk Savings: <strong>{sl.projectedDailyWalkSavingsMeters ?? 0} m/day</strong></div>
          {onNavigateTab && (
            <button type="button" onClick={() => onNavigateTab('slotting')} style={{ marginTop: 10 }}>
              Open Slotting
            </button>
          )}
        </div>

        <div className="panel">
          <h4 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Box size={16} color="#fbbf24" /> Cartonization & Freight
          </h4>
          <div>Packing Plans: <strong>{fp.totalCartonizationPlans ?? 0}</strong></div>
          <div>Avg Box Volume Fill: <strong>{formatPercent(fp.averageVolumeFillPct ?? 0)}</strong></div>
          <div>Carrier Quotes: <strong>{fp.totalQuotesGenerated ?? 0}</strong></div>
          <div>Awarded Freight: <strong>{formatCurrencyInr(fp.awardedFreightSpendInr ?? 0)}</strong></div>
          {onNavigateTab && (
            <button type="button" onClick={() => onNavigateTab('cartonization')} style={{ marginTop: 10 }}>
              Open Freight Rating
            </button>
          )}
        </div>

        <div className="panel">
          <h4 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <ClipboardCheck size={16} color="#c084fc" /> Reverse Logistics (RMA)
          </h4>
          <div>Total RMA Orders: <strong>{rma.totalRmaOrders ?? 0}</strong></div>
          <div>Open Refurbishments: <strong>{rma.openRefurbishments ?? 0}</strong></div>
          <div>Recovery Value: <strong>{formatCurrencyInr(rma.totalRecoveryValueInr ?? 0)}</strong></div>
          <div>Vendor Credits: <strong>{formatCurrencyInr(rma.totalApprovedVendorCreditsInr ?? 0)}</strong></div>
          {onNavigateTab && (
            <button type="button" onClick={() => onNavigateTab('rma-inspection')} style={{ marginTop: 10 }}>
              Open RMA Triage
            </button>
          )}
        </div>

        <div className="panel">
          <h4 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Hammer size={16} color="#fb923c" /> Kitting & VAS
          </h4>
          <div>Active Kit BOMs: <strong>{kit.activeBoms ?? 0}</strong></div>
          <div>Open Work Orders: <strong>{kit.openWorkOrders ?? 0}</strong></div>
          <div>Pending VAS Tasks: <strong>{kit.pendingVasTasks ?? 0}</strong></div>
          <div>VAS Revenue: <strong>{formatCurrencyInr(kit.totalVasRevenueInr ?? 0)}</strong></div>
          {onNavigateTab && (
            <button type="button" onClick={() => onNavigateTab('kitting-vas')} style={{ marginTop: 10 }}>
              Open Kitting & VAS
            </button>
          )}
        </div>
      </div>

      <div className="panel">
        <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
          <Activity size={16} color="#38bdf8" /> Subsystem Performance Pillars (%)
        </h3>
        <div style={{ width: '100%', height: 240 }}>
          <ResponsiveContainer>
            <BarChart data={scoreChartData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="pillar" stroke="#94a3b8" />
              <YAxis domain={[0, 100]} stroke="#94a3b8" />
              <Tooltip />
              <Bar dataKey="score" fill="#38bdf8" name="Score %" />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>
    </div>
  );
}
