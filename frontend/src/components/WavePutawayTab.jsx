import { Layers, Package, Plus } from 'lucide-react';
import { useEffect, useState } from 'react';
import { useAsyncAction } from '../hooks/useEnterpriseData';
import { enterpriseApi } from '../services/enterpriseApi';
import { formatDateTime, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function WavePutawayTab({
  warehouses = [],
  products = [],
  salesOrders = [],
  initialWaves = null,
  initialPutaway = null,
  setToast,
  refreshAll,
}) {
  const [waves, setWaves] = useState(initialWaves || []);
  const [putawayTasks, setPutawayTasks] = useState(initialPutaway || []);
  const [selectedWave, setSelectedWave] = useState(null);
  const [waveLines, setWaveLines] = useState([]);

  // Wave creation form
  const [waveWhId, setWaveWhId] = useState(() => warehouses[0]?.id || 1);
  const [wavePriority, setWavePriority] = useState('HIGH');
  const [selectedSoId, setSelectedSoId] = useState(() => salesOrders[0]?.id || '');

  // Putaway creation form
  const [putWhId, setPutWhId] = useState(() => warehouses[0]?.id || 1);
  const [putProdId, setPutProdId] = useState(() => products[0]?.id || 1);
  const [putQty, setPutQty] = useState(25);
  const [putRef, setPutRef] = useState('GRN-AUTO');

  const loadData = async () => {
    try {
      const [waveList, putList] = await Promise.all([
        enterpriseApi.listWaves(),
        enterpriseApi.listPutawayTasks(),
      ]);
      setWaves(waveList || []);
      setPutawayTasks(putList || []);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load wave and putaway queues');
    }
  };

  useEffect(() => {
    if (!initialWaves && !initialPutaway) {
      loadData();
    }
  }, []);

  const { busy, execute } = useAsyncAction(setToast, async () => {
    await loadData();
    if (refreshAll) await refreshAll();
  });

  const openWaveDetails = async (waveId) => {
    try {
      const details = await enterpriseApi.getWave(waveId);
      setSelectedWave(details.wave);
      setWaveLines(details.lines || []);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to inspect wave lines');
    }
  };

  const eligibleOrders = salesOrders.filter(
    (o) => Number(o.warehouseId) === Number(waveWhId) && o.status !== 'CANCELLED' && o.status !== 'SHIPPED'
  );

  return (
    <div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(420px, 1fr))', gap: 18 }}>
        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Layers size={17} color="#60a5fa" /> Build Pick Wave
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <select value={waveWhId} onChange={(e) => setWaveWhId(Number(e.target.value))}>
              {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <select value={selectedSoId} onChange={(e) => setSelectedSoId(Number(e.target.value))}>
              <option value="">Select Sales Order...</option>
              {eligibleOrders.map((so) => (
                <option key={so.id} value={so.id}>{so.orderNumber} ({so.status})</option>
              ))}
            </select>
            <select value={wavePriority} onChange={(e) => setWavePriority(e.target.value)}>
              <option value="URGENT">URGENT</option>
              <option value="HIGH">HIGH</option>
              <option value="NORMAL">NORMAL</option>
            </select>
            <button
              className="btn-primary"
              disabled={busy || !selectedSoId}
              onClick={() =>
                execute(
                  () =>
                    enterpriseApi.createWave({
                      warehouseId: waveWhId,
                      salesOrderIds: [Number(selectedSoId)],
                      priorityLevel: wavePriority,
                      assignedPicker: 'staff@wms.demo',
                    }),
                  'Pick wave created'
                )
              }
              style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}
            >
              <Plus size={14} /> Create Wave
            </button>
          </div>
        </div>

        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Package size={17} color="#60a5fa" /> Directed Bin Putaway Task
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <select value={putWhId} onChange={(e) => setPutWhId(Number(e.target.value))}>
              {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <select value={putProdId} onChange={(e) => setPutProdId(Number(e.target.value))}>
              {products.slice(0, 30).map((p) => (
                <option key={p.id} value={p.id}>{p.sku}</option>
              ))}
            </select>
            <input type="number" min={1} value={putQty} onChange={(e) => setPutQty(Number(e.target.value))} style={{ width: 80 }} />
            <input value={putRef} onChange={(e) => setPutRef(e.target.value)} placeholder="Source Ref" style={{ width: 120 }} />
            <button
              className="btn-primary"
              disabled={busy}
              onClick={() =>
                execute(
                  () =>
                    enterpriseApi.createPutawayTask({
                      warehouseId: putWhId,
                      productId: putProdId,
                      quantity: putQty,
                      sourceReference: putRef,
                      assignedTo: 'staff@wms.demo',
                    }),
                  'Directed putaway task queued'
                )
              }
            >
              Auto-Slot Putaway
            </button>
          </div>
        </div>
      </div>

      <div className="panel table-wrap">
        <h3 style={{ marginTop: 0 }}>Active Pick Waves ({waves.length})</h3>
        <table>
          <thead>
            <tr>
              <th>Wave Code</th>
              <th>Warehouse</th>
              <th>Priority</th>
              <th>Orders</th>
              <th>Picked / Total Units</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {waves.length === 0 ? (
              <tr>
                <td colSpan={7} style={{ textAlign: 'center', color: '#94a3b8' }}>No pick waves created yet.</td>
              </tr>
            ) : (
              waves.map((w) => (
                <tr key={w.id}>
                  <td><strong>{w.waveCode}</strong></td>
                  <td>WH-{w.warehouseId}</td>
                  <td><span className="badge">{w.priorityLevel}</span></td>
                  <td>{w.totalOrders}</td>
                  <td>{w.pickedUnits} / {w.totalUnits}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(w.status)}>{w.status}</span></td>
                  <td style={{ display: 'flex', gap: 6 }}>
                    <button className="btn-outline" onClick={() => openWaveDetails(w.id)}>Lines</button>
                    {w.status === 'DRAFT' && (
                      <button
                        className="btn-green"
                        disabled={busy}
                        onClick={() => execute(() => enterpriseApi.releaseWave(w.id), `Released ${w.waveCode}`)}
                      >
                        Release Wave
                      </button>
                    )}
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {selectedWave && (
        <div className="panel table-wrap">
          <h3 style={{ marginTop: 0 }}>Wave Pick Lines: {selectedWave.waveCode}</h3>
          <table>
            <thead>
              <tr>
                <th>Order ID</th>
                <th>SKU</th>
                <th>Bin Location</th>
                <th>Requested</th>
                <th>Picked</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {waveLines.map((line) => (
                <tr key={line.id}>
                  <td>SO-{line.salesOrderId}</td>
                  <td><strong>{line.sku}</strong></td>
                  <td>{line.binCode}</td>
                  <td>{line.requestedQty}</td>
                  <td>{line.pickedQty}</td>
                  <td>
                    {!line.completed && selectedWave.status !== 'DRAFT' && (
                      <button
                        className="btn-green"
                        disabled={busy}
                        onClick={() =>
                          execute(async () => {
                            await enterpriseApi.confirmPickLine(selectedWave.id, {
                              lineId: line.id,
                              pickedQty: line.requestedQty,
                            });
                            await openWaveDetails(selectedWave.id);
                          }, `Picked ${line.sku}`)
                        }
                      >
                        Confirm Full Pick
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className="panel table-wrap">
        <h3 style={{ marginTop: 0 }}>Directed Putaway Queue ({putawayTasks.length})</h3>
        <table>
          <thead>
            <tr>
              <th>Task Code</th>
              <th>Warehouse</th>
              <th>Target Bin</th>
              <th>Qty</th>
              <th>Source Ref</th>
              <th>Created</th>
              <th>Status</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {putawayTasks.length === 0 ? (
              <tr>
                <td colSpan={8} style={{ textAlign: 'center', color: '#94a3b8' }}>No putaway tasks queued.</td>
              </tr>
            ) : (
              putawayTasks.map((t) => (
                <tr key={t.id}>
                  <td><strong>{t.taskCode}</strong></td>
                  <td>WH-{t.warehouseId}</td>
                  <td><span className="badge">{t.targetBinCode}</span></td>
                  <td>{t.quantity}</td>
                  <td>{t.sourceReference || '-'}</td>
                  <td>{formatDateTime(t.createdAt)}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(t.status)}>{t.status}</span></td>
                  <td>
                    {t.status !== 'COMPLETED' && (
                      <button
                        className="btn-green"
                        disabled={busy}
                        onClick={() => execute(() => enterpriseApi.completePutawayTask(t.id), `Putaway ${t.taskCode} completed`)}
                      >
                        Complete Putaway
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
  );
}
