import { Check, Compass, Cpu, Plus, RefreshCw, X } from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { extendedWmsApi } from '../services/extendedWmsApi';
import { formatPercent, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function SlottingOptimizationTab({
  warehouses = [],
  products = [],
  initialOverview = null,
  initialBins = null,
  initialProfiles = null,
  initialRecommendations = null,
  setToast,
}) {
  const [overview, setOverview] = useState(initialOverview);
  const [bins, setBins] = useState(initialBins || []);
  const [profiles, setProfiles] = useState(initialProfiles || []);
  const [recommendations, setRecommendations] = useState(initialRecommendations || []);
  const [busy, setBusy] = useState(false);

  // Bin spec form
  const [binWhId, setBinWhId] = useState(() => warehouses[0]?.id || 1);
  const [binCode, setBinCode] = useState('A-01-GZ-01');
  const [zoneCode, setZoneCode] = useState('PICK-Z1');
  const [ergoTier, setErgoTier] = useState('GOLDEN_ZONE_WAIST');
  const [distanceMeters, setDistanceMeters] = useState(8);
  const [maxWeightKg, setMaxWeightKg] = useState(650);

  // SKU profile form
  const [profWhId, setProfWhId] = useState(() => warehouses[0]?.id || 1);
  const [profProductId, setProfProductId] = useState(() => products[0]?.id || 1);
  const [currentBin, setCurrentBin] = useState('R-09-HB-14');
  const [dailyHits, setDailyHits] = useState(42);
  const [unitWeight, setUnitWeight] = useState(1.4);
  const [unitVolume, setUnitVolume] = useState(1800);
  const [xyzClass, setXyzClass] = useState('X_UNIFORM_DEMAND');

  // Optimization strategy
  const [strategy, setStrategy] = useState('TRAVEL_DISTANCE_MINIMIZATION');

  const loadSlottingData = async () => {
    setBusy(true);
    try {
      const [ov, binList, profList, recList] = await Promise.all([
        extendedWmsApi.getSlottingOverview(),
        extendedWmsApi.listSlottingBins(),
        extendedWmsApi.listSlottingProfiles(),
        extendedWmsApi.listSlottingRecommendations(),
      ]);
      setOverview(ov || null);
      setBins(binList || []);
      setProfiles(profList || []);
      setRecommendations(recList || []);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load slotting optimization data');
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    if (!initialBins && !initialProfiles && !initialRecommendations) {
      loadSlottingData();
    }
  }, []);

  const handleSaveBin = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await extendedWmsApi.upsertSlottingBin({
        warehouseId: Number(binWhId),
        binCode,
        zoneCode,
        ergonomicTier: ergoTier,
        distanceFromPackMeters: Number(distanceMeters),
        lengthCm: 120,
        widthCm: 100,
        heightCm: 140,
        maxWeightKg: Number(maxWeightKg),
        occupiedVolumePct: 15,
        pickFaceActive: true,
      });
      if (setToast) setToast(`Saved bin spec ${binCode}`);
      await loadSlottingData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to save bin spec');
    } finally {
      setBusy(false);
    }
  };

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await extendedWmsApi.upsertSlottingProfile({
        warehouseId: Number(profWhId),
        productId: Number(profProductId),
        currentBinCode: currentBin,
        dailyPickHits: Number(dailyHits),
        avgUnitsPerPick: 2,
        unitWeightKg: Number(unitWeight),
        unitVolumeCm3: Number(unitVolume),
        xyzClass,
        heavyCrushableFlag: false,
      });
      if (setToast) setToast('Saved SKU velocity profile & recalculated ABC segments');
      await loadSlottingData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to save SKU profile');
    } finally {
      setBusy(false);
    }
  };

  const handleRunOptimization = async () => {
    setBusy(true);
    try {
      const created = await extendedWmsApi.runSlottingOptimization({
        warehouseId: Number(profWhId),
        strategy,
        maxRecommendations: 25,
      });
      if (setToast) setToast(`Generated ${created?.length ?? 0} slotting recommendations`);
      await loadSlottingData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Slotting optimization failed');
    } finally {
      setBusy(false);
    }
  };

  const handleDecision = async (recId, action) => {
    setBusy(true);
    try {
      if (action === 'apply') {
        await extendedWmsApi.applySlottingRecommendation(recId);
        if (setToast) setToast('Applied slotting move recommendation');
      } else {
        await extendedWmsApi.rejectSlottingRecommendation(recId);
        if (setToast) setToast('Rejected recommendation');
      }
      await loadSlottingData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to update recommendation');
    } finally {
      setBusy(false);
    }
  };

  const abcChartData = useMemo(() => {
    const matrix = overview?.abcXyzMatrixCounts || {};
    return Object.entries(matrix).map(([cell, count]) => ({ cell, count }));
  }, [overview]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Pick-Face Bins Configured</div>
          <div style={{ fontSize: 24, fontWeight: 700 }}>{overview?.totalBins ?? bins.length}</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Golden-Zone A-SKU Coverage</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#34d399' }}>
            {formatPercent(overview?.goldenZoneACoveragePercent ?? 0)}
          </div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Pending Move Proposals</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#fbbf24' }}>{overview?.pendingRecommendations ?? 0}</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Projected Walk Savings</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#60a5fa' }}>
            {overview?.projectedDailyWalkSavingsMeters ?? 0} m/day
          </div>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(340px, 1fr))', gap: 18 }}>
        <form className="panel" onSubmit={handleSaveBin}>
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Compass size={16} color="#60a5fa" /> Register Physical Bin Spec
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <select value={binWhId} onChange={(e) => setBinWhId(Number(e.target.value))}>
              {(warehouses.length ? warehouses : [{ id: 1, code: 'WH-MAIN' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <input value={binCode} onChange={(e) => setBinCode(e.target.value)} placeholder="Bin Code" required />
            <input value={zoneCode} onChange={(e) => setZoneCode(e.target.value)} placeholder="Zone" required />
            <select value={ergoTier} onChange={(e) => setErgoTier(e.target.value)}>
              <option value="GOLDEN_ZONE_WAIST">GOLDEN_ZONE_WAIST</option>
              <option value="EYE_LEVEL_LIGHT">EYE_LEVEL_LIGHT</option>
              <option value="FLOOR_HEAVY_PALLET">FLOOR_HEAVY_PALLET</option>
              <option value="HIGH_BAY_RESERVE">HIGH_BAY_RESERVE</option>
            </select>
            <input type="number" min="1" value={distanceMeters} onChange={(e) => setDistanceMeters(e.target.value)} placeholder="Pack Distance (m)" />
            <input type="number" min="10" value={maxWeightKg} onChange={(e) => setMaxWeightKg(e.target.value)} placeholder="Max Kg" />
          </div>
          <button type="submit" disabled={busy} style={{ marginTop: 12, display: 'inline-flex', gap: 6, alignItems: 'center' }}>
            <Plus size={14} /> Save Bin Spec
          </button>
        </form>

        <form className="panel" onSubmit={handleSaveProfile}>
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Cpu size={16} color="#34d399" /> Profile SKU Velocity & Run Optimizer
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <select value={profWhId} onChange={(e) => setProfWhId(Number(e.target.value))}>
              {(warehouses.length ? warehouses : [{ id: 1, code: 'WH-MAIN' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <select value={profProductId} onChange={(e) => setProfProductId(Number(e.target.value))}>
              {(products.length ? products : [{ id: 1, sku: 'SKU-001', name: 'Sample SKU' }]).map((p) => (
                <option key={p.id} value={p.id}>{p.sku} - {p.name}</option>
              ))}
            </select>
            <input value={currentBin} onChange={(e) => setCurrentBin(e.target.value)} placeholder="Current Bin Code" />
            <input type="number" min="0" value={dailyHits} onChange={(e) => setDailyHits(e.target.value)} placeholder="Daily Pick Hits" />
            <input type="number" step="0.1" value={unitWeight} onChange={(e) => setUnitWeight(e.target.value)} placeholder="Unit Wt (kg)" />
            <select value={xyzClass} onChange={(e) => setXyzClass(e.target.value)}>
              <option value="X_UNIFORM_DEMAND">X_UNIFORM_DEMAND</option>
              <option value="Y_SEASONAL_MODERATE">Y_SEASONAL_MODERATE</option>
              <option value="Z_ERRATIC_SPIKE">Z_ERRATIC_SPIKE</option>
            </select>
          </div>
          <div style={{ display: 'flex', gap: 8, marginTop: 12, flexWrap: 'wrap' }}>
            <button type="submit" disabled={busy}>Save Profile</button>
            <select value={strategy} onChange={(e) => setStrategy(e.target.value)}>
              <option value="TRAVEL_DISTANCE_MINIMIZATION">TRAVEL_DISTANCE_MINIMIZATION</option>
              <option value="GOLDEN_ZONE_ERGONOMICS">GOLDEN_ZONE_ERGONOMICS</option>
              <option value="CUBE_UTILIZATION_MAX">CUBE_UTILIZATION_MAX</option>
              <option value="FAMILY_GROUPING_AFFINITY">FAMILY_GROUPING_AFFINITY</option>
            </select>
            <button type="button" onClick={handleRunOptimization} disabled={busy}>Run Slotting Engine</button>
            <button type="button" onClick={loadSlottingData} disabled={busy} style={{ display: 'inline-flex', gap: 4, alignItems: 'center' }}>
              <RefreshCw size={14} /> Refresh
            </button>
          </div>
        </form>
      </div>

      {abcChartData.length > 0 && (
        <div className="panel">
          <h3 style={{ marginTop: 0 }}>ABC-XYZ Demand Matrix Distribution</h3>
          <div style={{ width: '100%', height: 220 }}>
            <ResponsiveContainer>
              <BarChart data={abcChartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                <XAxis dataKey="cell" stroke="#94a3b8" />
                <YAxis stroke="#94a3b8" />
                <Tooltip />
                <Bar dataKey="count" fill="#60a5fa" name="SKU Count" />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      )}

      <div className="panel">
        <h3 style={{ marginTop: 0 }}>Actionable Relocation Recommendations ({recommendations.length})</h3>
        <div style={{ overflowX: 'auto' }}>
          <table className="wms-table">
            <thead>
              <tr>
                <th>Code</th>
                <th>SKU</th>
                <th>From Bin</th>
                <th>Recommended Bin</th>
                <th>Daily Savings</th>
                <th>Status</th>
                <th>Rationale</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {recommendations.map((rec) => (
                <tr key={rec.id}>
                  <td><strong>{rec.recommendationCode}</strong></td>
                  <td>{rec.sku}</td>
                  <td>{rec.fromBinCode || 'UNASSIGNED'}</td>
                  <td><strong>{rec.recommendedBinCode}</strong></td>
                  <td>{rec.estimatedDailyMetersSaved} m/day</td>
                  <td><span className="badge" style={getStatusBadgeStyle(rec.status)}>{rec.status}</span></td>
                  <td style={{ maxWidth: 320 }}>{rec.rationale}</td>
                  <td style={{ display: 'flex', gap: 6 }}>
                    <button type="button" disabled={busy || rec.status !== 'PROPOSED'} onClick={() => handleDecision(rec.id, 'apply')}>
                      <Check size={13} /> Apply
                    </button>
                    <button type="button" disabled={busy || rec.status !== 'PROPOSED'} onClick={() => handleDecision(rec.id, 'reject')}>
                      <X size={13} /> Reject
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="panel">
        <h3 style={{ marginTop: 0 }}>SKU Velocity Profiles ({profiles.length})</h3>
        <div style={{ overflowX: 'auto' }}>
          <table className="wms-table">
            <thead>
              <tr>
                <th>SKU</th>
                <th>Current Bin</th>
                <th>ABC</th>
                <th>XYZ</th>
                <th>Daily Picks</th>
                <th>Unit Wt (kg)</th>
              </tr>
            </thead>
            <tbody>
              {profiles.map((p) => (
                <tr key={p.id}>
                  <td><strong>{p.sku}</strong></td>
                  <td>{p.currentBinCode || '-'}</td>
                  <td>{p.abcClass}</td>
                  <td>{p.xyzClass}</td>
                  <td>{p.dailyPickHits}</td>
                  <td>{p.unitWeightKg}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
