import { CheckCircle2, ClipboardList, Plus } from 'lucide-react';
import { useEffect, useState } from 'react';
import { useAsyncAction } from '../hooks/useEnterpriseData';
import { enterpriseApi } from '../services/enterpriseApi';
import { formatCurrencyInr, formatDateTime, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function CycleCountTab({ warehouses = [], products = [], initialPlans = null, setToast, refreshAll }) {
  const [plans, setPlans] = useState(initialPlans || []);
  const [selectedPlan, setSelectedPlan] = useState(null);
  const [planLines, setPlanLines] = useState([]);
  const [countInputs, setCountInputs] = useState({});

  // Form state
  const [warehouseId, setWarehouseId] = useState(() => warehouses[0]?.id || 1);
  const [zoneCode, setZoneCode] = useState('Z-1');
  const [assignedCounter, setAssignedCounter] = useState('staff@wms.demo');
  const [blindCount, setBlindCount] = useState(true);
  const [notes, setNotes] = useState('Scheduled physical verification');

  const loadPlans = async () => {
    try {
      const list = await enterpriseApi.listCycleCounts();
      setPlans(list || []);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load cycle count plans');
    }
  };

  useEffect(() => {
    if (!initialPlans) {
      loadPlans();
    }
  }, []);

  const { busy, execute } = useAsyncAction(setToast, async () => {
    await loadPlans();
    if (refreshAll) await refreshAll();
  });

  const openPlan = async (planId) => {
    try {
      const details = await enterpriseApi.getCycleCount(planId);
      setSelectedPlan(details.plan);
      setPlanLines(details.lines || []);
      const initialMap = {};
      for (const line of details.lines || []) {
        initialMap[line.id] = line.countedQty ?? line.expectedQty ?? 0;
      }
      setCountInputs(initialMap);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load plan lines');
    }
  };

  const handleCreatePlan = (e) => {
    e.preventDefault();
    const productIds = products.slice(0, 5).map((p) => p.id);
    execute(
      () =>
        enterpriseApi.createCycleCount({
          warehouseId,
          zoneCode,
          assignedCounter,
          blindCount,
          productIds: productIds.length > 0 ? productIds : null,
          notes,
        }),
      'Cycle count plan created'
    );
  };

  const handleSubmitCounts = () => {
    if (!selectedPlan) return;
    const lines = planLines.map((line) => ({
      lineId: line.id,
      countedQty: Number(countInputs[line.id] ?? 0),
      discrepancyReason: 'Physical cycle verification',
    }));
    execute(async () => {
      const updated = await enterpriseApi.submitCycleCount(selectedPlan.id, { lines });
      setSelectedPlan(updated);
      await openPlan(selectedPlan.id);
    }, `Counts submitted for ${selectedPlan.planCode}`);
  };

  return (
    <div>
      <div className="panel">
        <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
          <ClipboardList size={17} color="#60a5fa" /> Schedule Cycle Count Audit
        </h3>
        <form onSubmit={handleCreatePlan} style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
          <select value={warehouseId} onChange={(e) => setWarehouseId(Number(e.target.value))}>
            {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
              <option key={w.id} value={w.id}>{w.code}</option>
            ))}
          </select>
          <input value={zoneCode} onChange={(e) => setZoneCode(e.target.value)} placeholder="Zone (e.g. Z-1)" style={{ width: 110 }} />
          <input value={assignedCounter} onChange={(e) => setAssignedCounter(e.target.value)} placeholder="Counter Email" style={{ width: 180 }} />
          <input value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Audit Notes" style={{ width: 220 }} />
          <label style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontSize: 12, color: '#cbd5e1' }}>
            <input type="checkbox" checked={blindCount} onChange={(e) => setBlindCount(e.target.checked)} />
            Blind Count
          </label>
          <button type="submit" disabled={busy} className="btn-primary" style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
            <Plus size={14} /> Create Count Plan
          </button>
        </form>
      </div>

      <div className="panel table-wrap">
        <h3 style={{ marginTop: 0 }}>Cycle Count Plans ({plans.length})</h3>
        <table>
          <thead>
            <tr>
              <th>Plan Code</th>
              <th>Warehouse</th>
              <th>Zone</th>
              <th>Counter</th>
              <th>Progress</th>
              <th>Variance Units</th>
              <th>Variance Value</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {plans.length === 0 ? (
              <tr>
                <td colSpan={9} style={{ textAlign: 'center', color: '#94a3b8' }}>No cycle count plans scheduled yet.</td>
              </tr>
            ) : (
              plans.map((plan) => (
                <tr key={plan.id}>
                  <td><strong>{plan.planCode}</strong></td>
                  <td>WH-{plan.warehouseId}</td>
                  <td>{plan.zoneCode || '-'}</td>
                  <td>{plan.assignedCounter || '-'}</td>
                  <td>{plan.countedLines} / {plan.totalLines}</td>
                  <td style={{ color: plan.totalVarianceUnits === 0 ? '#34d399' : '#fb7185' }}>{plan.totalVarianceUnits}</td>
                  <td>{formatCurrencyInr(plan.totalVarianceValue)}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(plan.status)}>{plan.status}</span></td>
                  <td style={{ display: 'flex', gap: 6 }}>
                    <button className="btn-outline" onClick={() => openPlan(plan.id)}>Inspect Lines</button>
                    {plan.status === 'PENDING_APPROVAL' && (
                      <button
                        className="btn-green"
                        disabled={busy}
                        onClick={() => execute(() => enterpriseApi.reconcileCycleCount(plan.id), `Reconciled ${plan.planCode}`)}
                      >
                        Reconcile
                      </button>
                    )}
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {selectedPlan && (
        <div className="panel table-wrap">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
            <div>
              <h3 style={{ margin: 0 }}>Count Sheet: {selectedPlan.planCode}</h3>
              <div style={{ fontSize: 12, color: '#94a3b8' }}>
                Created: {formatDateTime(selectedPlan.createdAt)} • Blind mode: {selectedPlan.blindCount ? 'ON' : 'OFF'}
              </div>
            </div>
            <div style={{ display: 'flex', gap: 8 }}>
              {selectedPlan.status !== 'RECONCILED' && selectedPlan.status !== 'CANCELLED' && (
                <button className="btn-primary" disabled={busy} onClick={handleSubmitCounts} style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                  <CheckCircle2 size={14} /> Submit Physical Counts
                </button>
              )}
            </div>
          </div>
          <table>
            <thead>
              <tr>
                <th>SKU</th>
                <th>Bin</th>
                <th>Expected Qty</th>
                <th>Counted Qty</th>
                <th>Variance</th>
                <th>Variance Value</th>
              </tr>
            </thead>
            <tbody>
              {planLines.map((line) => (
                <tr key={line.id}>
                  <td><strong>{line.sku}</strong></td>
                  <td>{line.binCode}</td>
                  <td>{selectedPlan.blindCount && selectedPlan.status === 'PLANNED' ? 'HIDDEN' : line.expectedQty}</td>
                  <td>
                    <input
                      type="number"
                      min={0}
                      disabled={selectedPlan.status === 'RECONCILED' || selectedPlan.status === 'CANCELLED'}
                      value={countInputs[line.id] ?? 0}
                      onChange={(e) => setCountInputs({ ...countInputs, [line.id]: Number(e.target.value) })}
                      style={{ width: 90 }}
                    />
                  </td>
                  <td>{line.varianceQty}</td>
                  <td>{formatCurrencyInr(line.varianceValue)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
