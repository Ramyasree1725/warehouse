import { AlertTriangle, ArrowRightLeft, CheckCircle2, Layers, Plus, RefreshCw, Truck } from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';
import { extendedWmsApi } from '../services/extendedWmsApi';
import { formatDateTime, formatPercent, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function CrossDockTab({
  warehouses = [],
  products = [],
  initialSummary = null,
  initialLanes = null,
  initialOrders = null,
  setToast,
}) {
  const [summary, setSummary] = useState(initialSummary);
  const [lanes, setLanes] = useState(initialLanes || []);
  const [orders, setOrders] = useState(initialOrders || []);
  const [selectedOrder, setSelectedOrder] = useState(null);
  const [busy, setBusy] = useState(false);

  // Staging lane form
  const [laneWhId, setLaneWhId] = useState(() => warehouses[0]?.id || 1);
  const [laneCode, setLaneCode] = useState('CD-LANE-01');
  const [zoneCode, setZoneCode] = useState('FLOW-Z1');
  const [laneType, setLaneType] = useState('FLOW_THROUGH_DIRECT');
  const [maxPallets, setMaxPallets] = useState(24);
  const [maxWeightKg, setMaxWeightKg] = useState(18000);
  const [coldChain, setColdChain] = useState(false);

  // Cross-dock order form
  const [orderWhId, setOrderWhId] = useState(() => warehouses[0]?.id || 1);
  const [inboundRef, setInboundRef] = useState('ASN-8801');
  const [outboundRef, setOutboundRef] = useState('LOAD-5501');
  const [inboundDoor, setInboundDoor] = useState('DOCK-IN-1');
  const [outboundDoor, setOutboundDoor] = useState('DOCK-OUT-4');
  const [carrierName, setCarrierName] = useState('TCI Express Freight');
  const [priority, setPriority] = useState('EXPEDITED');
  const [productId, setProductId] = useState(() => products[0]?.id || 1);
  const [expectedQty, setExpectedQty] = useState(48);
  const [palletCount, setPalletCount] = useState(2);

  // Execution forms
  const [assignLaneId, setAssignLaneId] = useState('');
  const [scanQty, setScanQty] = useState(24);
  const [damagedQty, setDamagedQty] = useState(0);
  const [lpnCode, setLpnCode] = useState('LPN-CD-9001');
  const [loadQty, setLoadQty] = useState(24);

  const loadCrossDockData = async () => {
    setBusy(true);
    try {
      const [sumData, laneList, orderList] = await Promise.all([
        extendedWmsApi.getCrossDockSummary(),
        extendedWmsApi.listStagingLanes(),
        extendedWmsApi.listCrossDockOrders(),
      ]);
      setSummary(sumData || null);
      setLanes(laneList || []);
      setOrders(orderList || []);
      if (laneList?.length > 0 && !assignLaneId) {
        setAssignLaneId(laneList[0].id);
      }
      if (selectedOrder?.id) {
        const refreshed = await extendedWmsApi.getCrossDockOrder(selectedOrder.id);
        setSelectedOrder(refreshed);
      }
    } catch (err) {
      if (setToast) {
        setToast(err?.response?.data?.message || 'Unable to load cross-dock operations');
      }
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    if (!initialLanes && !initialOrders && !initialSummary) {
      loadCrossDockData();
    }
  }, []);

  const handleCreateLane = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await extendedWmsApi.createStagingLane({
        warehouseId: Number(laneWhId),
        laneCode,
        zoneCode,
        laneType,
        maxPalletCapacity: Number(maxPallets),
        maxWeightKg: Number(maxWeightKg),
        supportsColdChain: coldChain,
        linkedInboundDoor: inboundDoor,
        linkedOutboundDoor: outboundDoor,
      });
      if (setToast) setToast(`Created staging lane ${laneCode}`);
      await loadCrossDockData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to create staging lane');
    } finally {
      setBusy(false);
    }
  };

  const handleCreateOrder = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const now = new Date();
      const expectedArrivalAt = new Date(now.getTime() + 15 * 60000).toISOString().slice(0, 19);
      const targetDispatchAt = new Date(now.getTime() + 180 * 60000).toISOString().slice(0, 19);
      const created = await extendedWmsApi.createCrossDockOrder({
        warehouseId: Number(orderWhId),
        inboundReference: inboundRef,
        outboundReference: outboundRef,
        inboundDoorCode: inboundDoor,
        outboundDoorCode: outboundDoor,
        carrierName,
        priority,
        expectedArrivalAt,
        targetDispatchAt,
        lines: [
          {
            productId: Number(productId),
            expectedQty: Number(expectedQty),
            palletCount: Number(palletCount),
            unitWeightKg: 4.5,
            destinationCustomerCode: 'RETAIL-HUB-09',
          },
        ],
      });
      setSelectedOrder(created);
      if (setToast) setToast(`Created cross-dock order ${created.orderCode}`);
      await loadCrossDockData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to create cross-dock order');
    } finally {
      setBusy(false);
    }
  };

  const handleInspectOrder = async (orderId) => {
    setBusy(true);
    try {
      const detail = await extendedWmsApi.getCrossDockOrder(orderId);
      setSelectedOrder(detail);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to inspect order');
    } finally {
      setBusy(false);
    }
  };

  const handleAssignLane = async () => {
    if (!selectedOrder || !assignLaneId) return;
    setBusy(true);
    try {
      const updated = await extendedWmsApi.assignCrossDockLane(selectedOrder.id, {
        stagingLaneId: Number(assignLaneId),
      });
      setSelectedOrder(updated);
      if (setToast) setToast('Staging lane assigned');
      await loadCrossDockData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to assign staging lane');
    } finally {
      setBusy(false);
    }
  };

  const handleReceiveLine = async (lineId) => {
    if (!selectedOrder) return;
    setBusy(true);
    try {
      const updated = await extendedWmsApi.receiveCrossDockScan(selectedOrder.id, {
        lineId,
        receivedQty: Number(scanQty),
        damagedQty: Number(damagedQty),
        handlingUnitLpn: lpnCode,
      });
      setSelectedOrder(updated);
      if (setToast) setToast('Inbound cross-dock scan recorded');
      await loadCrossDockData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to record inbound scan');
    } finally {
      setBusy(false);
    }
  };

  const handleLoadLine = async (lineId) => {
    if (!selectedOrder) return;
    setBusy(true);
    try {
      const updated = await extendedWmsApi.loadCrossDockOutbound(selectedOrder.id, {
        lineId,
        loadedQty: Number(loadQty),
      });
      setSelectedOrder(updated);
      if (setToast) setToast('Loaded freight onto outbound trailer');
      await loadCrossDockData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to load outbound freight');
    } finally {
      setBusy(false);
    }
  };

  const handleDispatchOrder = async () => {
    if (!selectedOrder) return;
    setBusy(true);
    try {
      const updated = await extendedWmsApi.dispatchCrossDockOrder(selectedOrder.id);
      setSelectedOrder(updated);
      if (setToast) setToast(`Dispatched ${updated.orderCode}`);
      await loadCrossDockData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to dispatch cross-dock order');
    } finally {
      setBusy(false);
    }
  };

  const laneUtilizationMap = useMemo(() => {
    return lanes.map((lane) => ({
      ...lane,
      palletPct: lane.maxPalletCapacity ? Math.round((lane.occupiedPallets * 100) / lane.maxPalletCapacity) : 0,
    }));
  }, [lanes]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Active Cross-Dock Orders</div>
          <div style={{ fontSize: 24, fontWeight: 700 }}>{summary?.activeOrders ?? orders.length}</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Available Staging Lanes</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#34d399' }}>{summary?.availableLanes ?? 0}</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Avg Turnaround</div>
          <div style={{ fontSize: 24, fontWeight: 700 }}>{summary?.averageTurnaroundMinutes ?? 0} min</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>SLA Compliance</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#60a5fa' }}>
            {formatPercent(summary?.slaCompliancePercent ?? 100)}
          </div>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))', gap: 18 }}>
        <form className="panel" onSubmit={handleCreateLane}>
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Layers size={16} color="#60a5fa" /> Register Staging Lane
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <select value={laneWhId} onChange={(e) => setLaneWhId(Number(e.target.value))}>
              {(warehouses.length ? warehouses : [{ id: 1, code: 'WH-MAIN' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <input value={laneCode} onChange={(e) => setLaneCode(e.target.value)} placeholder="Lane Code" required />
            <input value={zoneCode} onChange={(e) => setZoneCode(e.target.value)} placeholder="Zone Code" required />
            <select value={laneType} onChange={(e) => setLaneType(e.target.value)}>
              <option value="FLOW_THROUGH_DIRECT">FLOW_THROUGH_DIRECT</option>
              <option value="INBOUND_BREAKDOWN">INBOUND_BREAKDOWN</option>
              <option value="OUTBOUND_CONSOLIDATION">OUTBOUND_CONSOLIDATION</option>
              <option value="REFRIGERATED_STAGING">REFRIGERATED_STAGING</option>
              <option value="HAZMAT_ISOLATION">HAZMAT_ISOLATION</option>
            </select>
            <input type="number" min="1" value={maxPallets} onChange={(e) => setMaxPallets(e.target.value)} placeholder="Max Pallets" />
            <input type="number" min="100" value={maxWeightKg} onChange={(e) => setMaxWeightKg(e.target.value)} placeholder="Max Weight Kg" />
          </div>
          <label style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 10, fontSize: 13 }}>
            <input type="checkbox" checked={coldChain} onChange={(e) => setColdChain(e.target.checked)} />
            Supports Cold-Chain Staging
          </label>
          <button type="submit" disabled={busy} style={{ marginTop: 12, display: 'inline-flex', alignItems: 'center', gap: 6 }}>
            <Plus size={14} /> Add Staging Lane
          </button>
        </form>

        <form className="panel" onSubmit={handleCreateOrder}>
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <ArrowRightLeft size={16} color="#34d399" /> Create Cross-Dock Flow Order
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <select value={orderWhId} onChange={(e) => setOrderWhId(Number(e.target.value))}>
              {(warehouses.length ? warehouses : [{ id: 1, code: 'WH-MAIN' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <select value={priority} onChange={(e) => setPriority(e.target.value)}>
              <option value="STANDARD">STANDARD</option>
              <option value="EXPEDITED">EXPEDITED</option>
              <option value="CRITICAL_SLA">CRITICAL_SLA</option>
              <option value="PERISHABLE_PRIORITY">PERISHABLE_PRIORITY</option>
            </select>
            <input value={inboundRef} onChange={(e) => setInboundRef(e.target.value)} placeholder="Inbound ASN" required />
            <input value={outboundRef} onChange={(e) => setOutboundRef(e.target.value)} placeholder="Outbound Load" required />
            <input value={inboundDoor} onChange={(e) => setInboundDoor(e.target.value)} placeholder="Inbound Door" />
            <input value={outboundDoor} onChange={(e) => setOutboundDoor(e.target.value)} placeholder="Outbound Door" />
            <select value={productId} onChange={(e) => setProductId(Number(e.target.value))}>
              {(products.length ? products : [{ id: 1, sku: 'SKU-001', name: 'Default Item' }]).map((p) => (
                <option key={p.id} value={p.id}>{p.sku} - {p.name}</option>
              ))}
            </select>
            <input value={carrierName} onChange={(e) => setCarrierName(e.target.value)} placeholder="Carrier" />
            <input type="number" min="1" value={expectedQty} onChange={(e) => setExpectedQty(e.target.value)} placeholder="Expected Qty" />
            <input type="number" min="1" value={palletCount} onChange={(e) => setPalletCount(e.target.value)} placeholder="Pallets" />
          </div>
          <button type="submit" disabled={busy} style={{ marginTop: 12, display: 'inline-flex', alignItems: 'center', gap: 6 }}>
            <Truck size={14} /> Schedule Flow-Through
          </button>
        </form>
      </div>

      <div className="panel">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
          <h3 style={{ margin: 0 }}>Staging Lanes Board ({lanes.length})</h3>
          <button type="button" onClick={loadCrossDockData} disabled={busy} style={{ display: 'inline-flex', gap: 6, alignItems: 'center' }}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>
        <div style={{ overflowX: 'auto' }}>
          <table className="wms-table">
            <thead>
              <tr>
                <th>Lane</th>
                <th>Zone</th>
                <th>Type</th>
                <th>Status</th>
                <th>Pallets</th>
                <th>Weight (kg)</th>
                <th>Cold Chain</th>
              </tr>
            </thead>
            <tbody>
              {laneUtilizationMap.map((lane) => (
                <tr key={lane.id}>
                  <td><strong>{lane.laneCode}</strong></td>
                  <td>{lane.zoneCode}</td>
                  <td>{lane.laneType}</td>
                  <td>
                    <span className="badge" style={getStatusBadgeStyle(lane.status)}>{lane.status}</span>
                  </td>
                  <td>{lane.occupiedPallets} / {lane.maxPalletCapacity} ({lane.palletPct}%)</td>
                  <td>{lane.currentWeightKg} / {lane.maxWeightKg}</td>
                  <td>{lane.supportsColdChain ? 'Yes' : 'No'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="panel">
        <h3 style={{ marginTop: 0 }}>Cross-Dock Flow Orders ({orders.length})</h3>
        <div style={{ overflowX: 'auto' }}>
          <table className="wms-table">
            <thead>
              <tr>
                <th>Order</th>
                <th>Inbound Ref</th>
                <th>Outbound Ref</th>
                <th>Priority</th>
                <th>Status</th>
                <th>Doors</th>
                <th>Target Dispatch</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {orders.map((ord) => (
                <tr key={ord.id}>
                  <td><strong>{ord.orderCode}</strong></td>
                  <td>{ord.inboundReference}</td>
                  <td>{ord.outboundReference}</td>
                  <td>{ord.priority}</td>
                  <td>
                    <span className="badge" style={getStatusBadgeStyle(ord.status)}>{ord.status}</span>
                  </td>
                  <td>{ord.inboundDoorCode || '-'} → {ord.outboundDoorCode || '-'}</td>
                  <td>{formatDateTime(ord.targetDispatchAt)}</td>
                  <td>
                    <button type="button" onClick={() => handleInspectOrder(ord.id)}>Manage</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {selectedOrder && (
        <div className="panel">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
            <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
              <CheckCircle2 size={16} color="#34d399" />
              Order {selectedOrder.orderCode} ({formatPercent(selectedOrder.fulfillmentPercent)} Loaded)
            </h3>
            <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
              <select value={assignLaneId} onChange={(e) => setAssignLaneId(e.target.value)}>
                <option value="">Select Staging Lane</option>
                {lanes.map((l) => (
                  <option key={l.id} value={l.id}>{l.laneCode} ({l.status})</option>
                ))}
              </select>
              <button type="button" onClick={handleAssignLane} disabled={busy}>Assign Lane</button>
              <button type="button" onClick={handleDispatchOrder} disabled={busy}>Dispatch Outbound</button>
            </div>
          </div>

          {selectedOrder.exceptionCode && selectedOrder.exceptionCode !== 'NONE' && (
            <div style={{ marginTop: 10, padding: 10, borderRadius: 6, background: '#451a03', color: '#fde68a', display: 'flex', gap: 8, alignItems: 'center' }}>
              <AlertTriangle size={16} /> Active Exception: {selectedOrder.exceptionCode}
            </div>
          )}

          <div style={{ display: 'flex', gap: 8, marginTop: 12, flexWrap: 'wrap' }}>
            <input type="number" min="1" value={scanQty} onChange={(e) => setScanQty(e.target.value)} placeholder="Scan Qty" style={{ width: 90 }} />
            <input type="number" min="0" value={damagedQty} onChange={(e) => setDamagedQty(e.target.value)} placeholder="Damaged" style={{ width: 90 }} />
            <input value={lpnCode} onChange={(e) => setLpnCode(e.target.value)} placeholder="Handling Unit LPN" style={{ width: 150 }} />
            <input type="number" min="1" value={loadQty} onChange={(e) => setLoadQty(e.target.value)} placeholder="Load Qty" style={{ width: 90 }} />
          </div>

          <div style={{ overflowX: 'auto', marginTop: 12 }}>
            <table className="wms-table">
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>Expected</th>
                  <th>Received</th>
                  <th>Allocated</th>
                  <th>Loaded</th>
                  <th>Damaged</th>
                  <th>Floor Actions</th>
                </tr>
              </thead>
              <tbody>
                {(selectedOrder.lines || []).map((line) => (
                  <tr key={line.id}>
                    <td>{line.sku}</td>
                    <td>{line.expectedQty}</td>
                    <td>{line.receivedQty}</td>
                    <td>{line.allocatedQty}</td>
                    <td>{line.loadedQty}</td>
                    <td>{line.damagedQty}</td>
                    <td style={{ display: 'flex', gap: 6 }}>
                      <button type="button" onClick={() => handleReceiveLine(line.id)} disabled={busy}>Receive Scan</button>
                      <button type="button" onClick={() => handleLoadLine(line.id)} disabled={busy}>Load Outbound</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
