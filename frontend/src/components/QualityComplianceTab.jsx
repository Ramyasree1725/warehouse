import { AlertTriangle, RefreshCw, ShieldAlert, ShieldCheck } from 'lucide-react';
import { useEffect, useState } from 'react';
import { useAsyncAction } from '../hooks/useEnterpriseData';
import { enterpriseApi } from '../services/enterpriseApi';
import { formatPercent, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function QualityComplianceTab({
  warehouses = [],
  products = [],
  initialHolds = null,
  initialPolicies = null,
  initialAlerts = null,
  initialScorecards = null,
  setToast,
  refreshAll,
}) {
  const [holds, setHolds] = useState(initialHolds || []);
  const [policies, setPolicies] = useState(initialPolicies || []);
  const [alerts, setAlerts] = useState(initialAlerts || []);
  const [scorecards, setScorecards] = useState(initialScorecards || []);

  // QA Hold Form
  const [holdWhId, setHoldWhId] = useState(() => warehouses[0]?.id || 1);
  const [holdProdId, setHoldProdId] = useState(() => products[0]?.id || 1);
  const [holdQty, setHoldQty] = useState(2);
  const [holdReason, setHoldReason] = useState('Damaged outer packaging inspection');

  // Reorder Policy Form
  const [polWhId, setPolWhId] = useState(() => warehouses[0]?.id || 1);
  const [polProdId, setPolProdId] = useState(() => products[0]?.id || 1);
  const [safetyStock, setSafetyStock] = useState(15);
  const [reorderPoint, setReorderPoint] = useState(30);
  const [maxStock, setMaxStock] = useState(250);
  const [leadDays, setLeadDays] = useState(5);
  const [avgDemand, setAvgDemand] = useState(3.5);

  const loadCompliance = async () => {
    try {
      const [hList, pList, aList, sList] = await Promise.all([
        enterpriseApi.listQualityHolds(),
        enterpriseApi.listReorderPolicies(),
        enterpriseApi.listAlerts(false),
        enterpriseApi.listSupplierScorecards(),
      ]);
      setHolds(hList || []);
      setPolicies(pList || []);
      setAlerts(aList || []);
      setScorecards(sList || []);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load compliance and alerts');
    }
  };

  useEffect(() => {
    if (!initialHolds && !initialPolicies && !initialAlerts && !initialScorecards) {
      loadCompliance();
    }
  }, []);

  const { busy, execute } = useAsyncAction(setToast, async () => {
    await loadCompliance();
    if (refreshAll) await refreshAll();
  });

  return (
    <div>
      <div className="panel">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10, marginBottom: 12 }}>
          <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <AlertTriangle size={17} color="#fbbf24" /> Operational Alerts &amp; SLA Watchtower ({alerts.length})
          </h3>
          <button
            className="btn-primary"
            disabled={busy}
            onClick={() => execute(() => enterpriseApi.scanAlerts(), 'Inventory & expiry alert scan completed')}
            style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}
          >
            <RefreshCw size={14} /> Run Threshold Scan
          </button>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Severity</th>
                <th>Category</th>
                <th>Title</th>
                <th>Details</th>
                <th>State</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {alerts.length === 0 ? (
                <tr>
                  <td colSpan={6} style={{ textAlign: 'center', color: '#94a3b8' }}>No operational alerts logged. Run Threshold Scan to inspect stock.</td>
                </tr>
              ) : (
                alerts.slice(0, 15).map((a) => (
                  <tr key={a.id}>
                    <td><span className="badge" style={getStatusBadgeStyle(a.severity)}>{a.severity}</span></td>
                    <td>{a.category}</td>
                    <td><strong>{a.title}</strong></td>
                    <td>{a.message}</td>
                    <td>{a.resolved ? 'RESOLVED' : a.acknowledged ? 'ACKNOWLEDGED' : 'OPEN'}</td>
                    <td style={{ display: 'flex', gap: 6 }}>
                      {!a.acknowledged && !a.resolved && (
                        <button className="btn-outline" disabled={busy} onClick={() => execute(() => enterpriseApi.acknowledgeAlert(a.id), 'Alert acknowledged')}>
                          Acknowledge
                        </button>
                      )}
                      {!a.resolved && (
                        <button className="btn-green" disabled={busy} onClick={() => execute(() => enterpriseApi.resolveAlert(a.id), 'Alert resolved')}>
                          Resolve
                        </button>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(420px, 1fr))', gap: 18 }}>
        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <ShieldAlert size={17} color="#f87171" /> Quality Quarantine Holds ({holds.length})
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 14 }}>
            <select value={holdWhId} onChange={(e) => setHoldWhId(Number(e.target.value))}>
              {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <select value={holdProdId} onChange={(e) => setHoldProdId(Number(e.target.value))}>
              {products.slice(0, 30).map((p) => (
                <option key={p.id} value={p.id}>{p.sku}</option>
              ))}
            </select>
            <input type="number" min={1} value={holdQty} onChange={(e) => setHoldQty(Number(e.target.value))} style={{ width: 70 }} />
            <input value={holdReason} onChange={(e) => setHoldReason(e.target.value)} placeholder="Quarantine Reason" style={{ width: 200 }} />
            <button
              className="btn-primary"
              disabled={busy}
              onClick={() =>
                execute(
                  () =>
                    enterpriseApi.createQualityHold({
                      warehouseId: holdWhId,
                      productId: holdProdId,
                      quantity: holdQty,
                      reason: holdReason,
                    }),
                  'Stock quarantined for QA inspection'
                )
              }
            >
              Quarantine
            </button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Hold Code</th>
                  <th>Qty</th>
                  <th>Reason</th>
                  <th>Status</th>
                  <th>Disposition</th>
                </tr>
              </thead>
              <tbody>
                {holds.map((h) => (
                  <tr key={h.id}>
                    <td><strong>{h.holdCode}</strong></td>
                    <td>{h.quantity}</td>
                    <td>{h.reason}</td>
                    <td><span className="badge" style={getStatusBadgeStyle(h.status)}>{h.status}</span></td>
                    <td style={{ display: 'flex', gap: 6 }}>
                      {(h.status === 'QUARANTINED' || h.status === 'UNDER_INSPECTION') && (
                        <>
                          <button
                            className="btn-green"
                            disabled={busy}
                            onClick={() =>
                              execute(
                                () => enterpriseApi.resolveQualityHold(h.id, { targetStatus: 'RELEASED', inspectorNotes: 'QA passed' }),
                                `Released ${h.holdCode}`
                              )
                            }
                          >
                            Release
                          </button>
                          <button
                            className="btn-outline"
                            disabled={busy}
                            onClick={() =>
                              execute(
                                () => enterpriseApi.resolveQualityHold(h.id, { targetStatus: 'SCRAPPED', inspectorNotes: 'QA failed' }),
                                `Scrapped ${h.holdCode}`
                              )
                            }
                          >
                            Scrap
                          </button>
                        </>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <ShieldCheck size={17} color="#34d399" /> Reorder Policies ({policies.length})
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 14 }}>
            <select value={polWhId} onChange={(e) => setPolWhId(Number(e.target.value))}>
              {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <select value={polProdId} onChange={(e) => setPolProdId(Number(e.target.value))}>
              {products.slice(0, 30).map((p) => (
                <option key={p.id} value={p.id}>{p.sku}</option>
              ))}
            </select>
            <input type="number" min={0} value={safetyStock} onChange={(e) => setSafetyStock(Number(e.target.value))} title="Safety Stock" style={{ width: 75 }} />
            <input type="number" min={0} value={reorderPoint} onChange={(e) => setReorderPoint(Number(e.target.value))} title="Reorder Point" style={{ width: 75 }} />
            <input type="number" min={1} value={maxStock} onChange={(e) => setMaxStock(Number(e.target.value))} title="Max Stock" style={{ width: 75 }} />
            <button
              className="btn-primary"
              disabled={busy}
              onClick={() =>
                execute(
                  () =>
                    enterpriseApi.upsertReorderPolicy({
                      warehouseId: polWhId,
                      productId: polProdId,
                      safetyStock,
                      reorderPoint,
                      maxStockLevel: maxStock,
                      leadTimeDays: leadDays,
                      avgDailyDemand: avgDemand,
                      autoReplenish: true,
                    }),
                  'Reorder policy saved'
                )
              }
            >
              Save Policy
            </button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>WH</th>
                  <th>Product ID</th>
                  <th>Safety</th>
                  <th>Reorder Pt</th>
                  <th>Max</th>
                  <th>Lead Time</th>
                </tr>
              </thead>
              <tbody>
                {policies.map((p) => (
                  <tr key={p.id}>
                    <td>WH-{p.warehouseId}</td>
                    <td>#{p.productId}</td>
                    <td>{p.safetyStock}</td>
                    <td>{p.reorderPoint}</td>
                    <td>{p.maxStockLevel}</td>
                    <td>{p.leadTimeDays} d</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <div className="panel table-wrap">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h3 style={{ margin: 0 }}>Supplier Performance Scorecards ({scorecards.length})</h3>
          <button
            className="btn-outline"
            disabled={busy}
            onClick={() => execute(() => enterpriseApi.refreshSupplierScorecards(), 'Supplier scorecards recalculated')}
          >
            Recalculate Scorecards
          </button>
        </div>
        <table>
          <thead>
            <tr>
              <th>Supplier</th>
              <th>Orders</th>
              <th>On-Time Rate</th>
              <th>Quality Acceptance</th>
              <th>Fill Rate</th>
              <th>Composite Score</th>
              <th>Tier</th>
            </tr>
          </thead>
          <tbody>
            {scorecards.map((s) => (
              <tr key={s.id || s.supplierId}>
                <td><strong>{s.supplierName}</strong></td>
                <td>{s.totalOrders}</td>
                <td>{formatPercent(s.onTimeRate)}</td>
                <td>{formatPercent(s.qualityAcceptanceRate)}</td>
                <td>{formatPercent(s.fillRate)}</td>
                <td><strong>{s.compositeScore}</strong></td>
                <td><span className="badge" style={getStatusBadgeStyle(s.tier)}>{s.tier}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
