import { AlertTriangle, Package, Plus } from 'lucide-react';
import { useEffect, useState } from 'react';
import { useAsyncAction } from '../hooks/useEnterpriseData';
import { enterpriseApi } from '../services/enterpriseApi';
import { getStatusBadgeStyle } from '../utils/wmsFormatters';

export function LotTraceabilityTab({
  warehouses = [],
  products = [],
  initialLots = null,
  initialRecalls = null,
  setToast,
}) {
  const [lots, setLots] = useState(initialLots || []);
  const [recalls, setRecalls] = useState(initialRecalls || []);
  const [inspectedLot, setInspectedLot] = useState(null);
  const [lotSerials, setLotSerials] = useState([]);

  // Register Lot form
  const [lotNumber, setLotNumber] = useState('LOT-2026-A1');
  const [whId, setWhId] = useState(() => warehouses[0]?.id || 1);
  const [prodId, setProdId] = useState(() => products[0]?.id || 1);
  const [receivedQty, setReceivedQty] = useState(10);
  const [serialCsv, setSerialCsv] = useState('SN-1001, SN-1002');

  // Recall form
  const [recallLot, setRecallLot] = useState('');
  const [recallSeverity, setRecallSeverity] = useState('HIGH');
  const [recallReason, setRecallReason] = useState('Quality defect reported by supplier');

  const loadTraceability = async () => {
    try {
      const [lotList, recallList] = await Promise.all([
        enterpriseApi.listLots(),
        enterpriseApi.listRecalls(),
      ]);
      setLots(lotList || []);
      setRecalls(recallList || []);
      if (lotList?.length > 0 && !recallLot) {
        setRecallLot(lotList[0].lotNumber);
      }
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load lot traceability data');
    }
  };

  useEffect(() => {
    if (!initialLots && !initialRecalls) {
      loadTraceability();
    }
  }, []);

  const { busy, execute } = useAsyncAction(setToast, loadTraceability);

  const inspectLot = async (lotNo) => {
    try {
      const res = await enterpriseApi.traceLot(lotNo);
      setInspectedLot(res.lot);
      setLotSerials(res.serialUnits || []);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to trace lot');
    }
  };

  return (
    <div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(400px, 1fr))', gap: 18 }}>
        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Package size={16} color="#60a5fa" /> Register Lot &amp; Serial Units
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <input value={lotNumber} onChange={(e) => setLotNumber(e.target.value)} placeholder="Lot Number" style={{ width: 130 }} />
            <select value={whId} onChange={(e) => setWhId(Number(e.target.value))}>
              {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <select value={prodId} onChange={(e) => setProdId(Number(e.target.value))}>
              {products.slice(0, 30).map((p) => (
                <option key={p.id} value={p.id}>{p.sku}</option>
              ))}
            </select>
            <input type="number" min={1} value={receivedQty} onChange={(e) => setReceivedQty(Number(e.target.value))} style={{ width: 70 }} />
            <input value={serialCsv} onChange={(e) => setSerialCsv(e.target.value)} placeholder="Comma-separated serials" style={{ width: 200 }} />
            <button
              className="btn-primary"
              disabled={busy}
              onClick={() => {
                const serialNumbers = serialCsv
                  .split(',')
                  .map((s) => s.trim())
                  .filter(Boolean);
                execute(
                  () =>
                    enterpriseApi.registerLot({
                      lotNumber,
                      warehouseId: whId,
                      productId: prodId,
                      receivedQty,
                      serialNumbers,
                    }),
                  `Registered lot ${lotNumber}`
                );
              }}
              style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}
            >
              <Plus size={14} /> Register Lot
            </button>
          </div>
        </div>

        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <AlertTriangle size={16} color="#f87171" /> Issue Lot Recall Notice
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <input value={recallLot} onChange={(e) => setRecallLot(e.target.value)} placeholder="Lot Number" style={{ width: 140 }} />
            <select value={recallSeverity} onChange={(e) => setRecallSeverity(e.target.value)}>
              <option value="CRITICAL">CRITICAL</option>
              <option value="HIGH">HIGH</option>
              <option value="MEDIUM">MEDIUM</option>
            </select>
            <input value={recallReason} onChange={(e) => setRecallReason(e.target.value)} placeholder="Recall Reason" style={{ width: 220 }} />
            <button
              className="btn-primary"
              disabled={busy || !recallLot}
              onClick={() =>
                execute(
                  () => enterpriseApi.issueRecall({ lotNumber: recallLot, severity: recallSeverity, reason: recallReason }),
                  `Recall issued for ${recallLot}`
                )
              }
            >
              Issue Recall
            </button>
          </div>
        </div>
      </div>

      <div className="panel table-wrap">
        <h3 style={{ marginTop: 0 }}>Lot Genealogy Registry ({lots.length})</h3>
        <table>
          <thead>
            <tr>
              <th>Lot Number</th>
              <th>Warehouse</th>
              <th>Product ID</th>
              <th>Received</th>
              <th>Remaining</th>
              <th>Status</th>
              <th>Trace</th>
            </tr>
          </thead>
          <tbody>
            {lots.length === 0 ? (
              <tr>
                <td colSpan={7} style={{ textAlign: 'center', color: '#94a3b8' }}>No lots registered yet.</td>
              </tr>
            ) : (
              lots.map((l) => (
                <tr key={l.id}>
                  <td><strong>{l.lotNumber}</strong></td>
                  <td>WH-{l.warehouseId}</td>
                  <td>#{l.productId}</td>
                  <td>{l.receivedQty}</td>
                  <td>{l.remainingQty}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(l.status)}>{l.status}</span></td>
                  <td><button className="btn-outline" onClick={() => inspectLot(l.lotNumber)}>Trace Serials</button></td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {inspectedLot && (
        <div className="panel table-wrap">
          <h3 style={{ marginTop: 0 }}>Serial Units for {inspectedLot.lotNumber} ({lotSerials.length})</h3>
          <table>
            <thead>
              <tr>
                <th>Serial Number</th>
                <th>State</th>
                <th>Assigned Order</th>
              </tr>
            </thead>
            <tbody>
              {lotSerials.map((s) => (
                <tr key={s.id}>
                  <td><strong>{s.serialNumber}</strong></td>
                  <td><span className="badge" style={getStatusBadgeStyle(s.state)}>{s.state}</span></td>
                  <td>{s.assignedOrderId ? `SO-${s.assignedOrderId}` : '-'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className="panel table-wrap">
        <h3 style={{ marginTop: 0 }}>Active Recall Notices ({recalls.length})</h3>
        <table>
          <thead>
            <tr>
              <th>Recall Code</th>
              <th>Lot Number</th>
              <th>Severity</th>
              <th>Affected Units</th>
              <th>Reason</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {recalls.map((r) => (
              <tr key={r.id}>
                <td><strong>{r.recallCode}</strong></td>
                <td>{r.lotNumber}</td>
                <td><span className="badge" style={getStatusBadgeStyle(r.severity)}>{r.severity}</span></td>
                <td>{r.affectedUnits}</td>
                <td>{r.reason}</td>
                <td><span className="badge">{r.status}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
