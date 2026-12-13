import { Boxes, CheckCircle2, Hammer, Plus, RefreshCw, Tag } from 'lucide-react';
import { useEffect, useState } from 'react';
import { extendedWmsApi } from '../services/extendedWmsApi';
import { formatCurrencyInr, formatDateTime, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function KittingVasTab({
  warehouses = [],
  products = [],
  initialOverview = null,
  initialBoms = null,
  initialWorkOrders = null,
  initialVasTasks = null,
  setToast,
}) {
  const [overview, setOverview] = useState(initialOverview);
  const [boms, setBoms] = useState(initialBoms || []);
  const [workOrders, setWorkOrders] = useState(initialWorkOrders || []);
  const [vasTasks, setVasTasks] = useState(initialVasTasks || []);
  const [busy, setBusy] = useState(false);

  // BOM form
  const [kitProductId, setKitProductId] = useState(() => products[0]?.id || 1);
  const [componentProductId, setComponentProductId] = useState(() => products[1]?.id || products[0]?.id || 2);
  const [bomCode, setBomCode] = useState('BOM-KIT-100');
  const [qtyPerKit, setQtyPerKit] = useState(2);
  const [assemblyFee, setAssemblyFee] = useState(55);

  // Kitting Work Order form
  const [woWhId, setWoWhId] = useState(() => warehouses[0]?.id || 1);
  const [woBomId, setWoBomId] = useState('');
  const [orderType, setOrderType] = useState('BUILD_TO_STOCK_KIT');
  const [targetKitQty, setTargetKitQty] = useState(10);
  const [stationCode, setStationCode] = useState('KIT-CELL-02');

  // VAS task form
  const [vasWhId, setVasWhId] = useState(() => warehouses[0]?.id || 1);
  const [refOrder, setRefOrder] = useState('SO-RETAIL-772');
  const [serviceType, setServiceType] = useState('RETAIL_BARCODE_LABELING');
  const [vasUnits, setVasUnits] = useState(60);
  const [vasUnitFee, setVasUnitFee] = useState(12);
  const [instructions, setInstructions] = useState('Apply MRP + EAN-13 retail stickers on outer polybags');

  const loadKittingData = async () => {
    setBusy(true);
    try {
      const [ov, bomList, woList, vasList] = await Promise.all([
        extendedWmsApi.getKittingOverview(),
        extendedWmsApi.listBoms(),
        extendedWmsApi.listKittingWorkOrders(),
        extendedWmsApi.listVasTasks(),
      ]);
      setOverview(ov || null);
      setBoms(bomList || []);
      setWorkOrders(woList || []);
      setVasTasks(vasList || []);
      if (bomList?.length > 0 && !woBomId) {
        setWoBomId(bomList[0].id);
      }
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load kitting & VAS data');
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    if (!initialBoms && !initialWorkOrders && !initialVasTasks) {
      loadKittingData();
    }
  }, []);

  const handleCreateBom = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await extendedWmsApi.createBom({
        kitProductId: Number(kitProductId),
        bomCode,
        versionTag: 'v1.0',
        standardLaborMinutes: 15,
        assemblyFeeInr: Number(assemblyFee),
        components: [
          {
            componentProductId: Number(componentProductId),
            qtyPerKit: Number(qtyPerKit),
            isOptional: false,
          },
        ],
      });
      if (setToast) setToast(`Created Kit BOM ${bomCode}`);
      await loadKittingData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to create Kit BOM');
    } finally {
      setBusy(false);
    }
  };

  const handleCreateWorkOrder = async (e) => {
    e.preventDefault();
    if (!woBomId) return;
    setBusy(true);
    try {
      const created = await extendedWmsApi.createKittingWorkOrder({
        warehouseId: Number(woWhId),
        bomId: Number(woBomId),
        orderType,
        targetKitQty: Number(targetKitQty),
        stationCode,
      });
      if (setToast) setToast(`Created kitting work order ${created.workOrderCode}`);
      await loadKittingData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to create kitting work order');
    } finally {
      setBusy(false);
    }
  };

  const handleCompleteWorkOrder = async (wo) => {
    setBusy(true);
    try {
      await extendedWmsApi.completeKittingWorkOrder(wo.id, {
        completedKitQty: Number(wo.targetKitQty),
      });
      if (setToast) setToast(`Completed assembly for ${wo.workOrderCode}`);
      await loadKittingData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to complete kitting work order');
    } finally {
      setBusy(false);
    }
  };

  const handleCreateVasTask = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const created = await extendedWmsApi.createVasTask({
        warehouseId: Number(vasWhId),
        referenceOrder: refOrder,
        serviceType,
        unitsToProcess: Number(vasUnits),
        unitFeeInr: Number(vasUnitFee),
        instructions,
      });
      if (setToast) setToast(`Scheduled VAS task ${created.vasCode}`);
      await loadKittingData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to create VAS task');
    } finally {
      setBusy(false);
    }
  };

  const handleCompleteVasTask = async (vasId) => {
    setBusy(true);
    try {
      await extendedWmsApi.completeVasTask(vasId);
      if (setToast) setToast('VAS task marked completed');
      await loadKittingData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to complete VAS task');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Active Kit BOMs</div>
          <div style={{ fontSize: 24, fontWeight: 700 }}>{overview?.activeBoms ?? boms.length}</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Open Kitting Work Orders</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#fbbf24' }}>{overview?.openWorkOrders ?? 0}</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Pending VAS Tasks</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#60a5fa' }}>{overview?.pendingVasTasks ?? 0}</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Completed VAS Revenue</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#34d399' }}>
            {formatCurrencyInr(overview?.totalVasRevenueInr ?? 0)}
          </div>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(340px, 1fr))', gap: 18 }}>
        <form className="panel" onSubmit={handleCreateBom}>
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Boxes size={16} color="#60a5fa" /> Define Kit Bill of Materials (BOM)
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <input value={bomCode} onChange={(e) => setBomCode(e.target.value)} placeholder="BOM Code" required />
            <input type="number" min="0" value={assemblyFee} onChange={(e) => setAssemblyFee(e.target.value)} placeholder="Assembly Fee INR" />
            <select value={kitProductId} onChange={(e) => setKitProductId(Number(e.target.value))}>
              {(products.length ? products : [{ id: 1, sku: 'KIT-001', name: 'Bundle SKU' }]).map((p) => (
                <option key={p.id} value={p.id}>Parent: {p.sku}</option>
              ))}
            </select>
            <select value={componentProductId} onChange={(e) => setComponentProductId(Number(e.target.value))}>
              {(products.length ? products : [{ id: 2, sku: 'CMP-001', name: 'Component' }]).map((p) => (
                <option key={p.id} value={p.id}>Comp: {p.sku}</option>
              ))}
            </select>
            <input type="number" min="1" value={qtyPerKit} onChange={(e) => setQtyPerKit(e.target.value)} placeholder="Qty per Kit" />
          </div>
          <button type="submit" disabled={busy} style={{ marginTop: 12, display: 'inline-flex', gap: 6, alignItems: 'center' }}>
            <Plus size={14} /> Create BOM
          </button>
        </form>

        <form className="panel" onSubmit={handleCreateWorkOrder}>
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Hammer size={16} color="#34d399" /> Schedule Kitting Assembly Work Order
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <select value={woWhId} onChange={(e) => setWoWhId(Number(e.target.value))}>
              {(warehouses.length ? warehouses : [{ id: 1, code: 'WH-MAIN' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <select value={woBomId} onChange={(e) => setWoBomId(e.target.value)}>
              <option value="">Select Kit BOM</option>
              {boms.map((b) => (
                <option key={b.id} value={b.id}>{b.bomCode} ({b.kitSku})</option>
              ))}
            </select>
            <select value={orderType} onChange={(e) => setOrderType(e.target.value)}>
              <option value="BUILD_TO_STOCK_KIT">BUILD_TO_STOCK_KIT</option>
              <option value="BUILD_TO_ORDER_KIT">BUILD_TO_ORDER_KIT</option>
              <option value="DEKIT_DISASSEMBLY">DEKIT_DISASSEMBLY</option>
            </select>
            <input type="number" min="1" value={targetKitQty} onChange={(e) => setTargetKitQty(e.target.value)} placeholder="Target Kits" />
            <input value={stationCode} onChange={(e) => setStationCode(e.target.value)} placeholder="Station Code" />
          </div>
          <div style={{ display: 'flex', gap: 8, marginTop: 12 }}>
            <button type="submit" disabled={busy || !woBomId}>Create Work Order</button>
            <button type="button" onClick={loadKittingData} disabled={busy} style={{ display: 'inline-flex', gap: 6, alignItems: 'center' }}>
              <RefreshCw size={14} /> Refresh
            </button>
          </div>
        </form>
      </div>

      <div className="panel">
        <h3 style={{ marginTop: 0 }}>Kitting Work Orders ({workOrders.length})</h3>
        <div style={{ overflowX: 'auto' }}>
          <table className="wms-table">
            <thead>
              <tr>
                <th>WO #</th>
                <th>Kit SKU</th>
                <th>Type</th>
                <th>Station</th>
                <th>Target / Completed</th>
                <th>Cost</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {workOrders.map((wo) => (
                <tr key={wo.id}>
                  <td><strong>{wo.workOrderCode}</strong></td>
                  <td>{wo.kitSku}</td>
                  <td>{wo.orderType}</td>
                  <td>{wo.stationCode}</td>
                  <td>{wo.targetKitQty} / {wo.completedKitQty}</td>
                  <td>{formatCurrencyInr(wo.totalAssemblyCostInr)}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(wo.status)}>{wo.status}</span></td>
                  <td>
                    <button
                      type="button"
                      disabled={busy || wo.status === 'QA_COMPLETED'}
                      onClick={() => handleCompleteWorkOrder(wo)}
                    >
                      <CheckCircle2 size={13} /> Complete Assembly
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <form className="panel" onSubmit={handleCreateVasTask}>
        <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
          <Tag size={16} color="#fbbf24" /> Value-Added Services (VAS) Queue ({vasTasks.length})
        </h3>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 8, marginBottom: 10 }}>
          <select value={vasWhId} onChange={(e) => setVasWhId(Number(e.target.value))}>
            {(warehouses.length ? warehouses : [{ id: 1, code: 'WH-MAIN' }]).map((w) => (
              <option key={w.id} value={w.id}>{w.code}</option>
            ))}
          </select>
          <input value={refOrder} onChange={(e) => setRefOrder(e.target.value)} placeholder="Order Ref" required />
          <select value={serviceType} onChange={(e) => setServiceType(e.target.value)}>
            <option value="RETAIL_BARCODE_LABELING">RETAIL_BARCODE_LABELING</option>
            <option value="GIFT_WRAPPING_INSERT">GIFT_WRAPPING_INSERT</option>
            <option value="SHRINK_WRAP_BUNDLE">SHRINK_WRAP_BUNDLE</option>
            <option value="CUSTOM_EXPORT_STICKERING">CUSTOM_EXPORT_STICKERING</option>
            <option value="PRE_RETAIL_HANGTAGGING">PRE_RETAIL_HANGTAGGING</option>
          </select>
          <input type="number" min="1" value={vasUnits} onChange={(e) => setVasUnits(e.target.value)} placeholder="Units" />
          <input type="number" step="0.5" value={vasUnitFee} onChange={(e) => setVasUnitFee(e.target.value)} placeholder="Fee/Unit INR" />
        </div>
        <div style={{ display: 'flex', gap: 8, marginBottom: 12 }}>
          <input value={instructions} onChange={(e) => setInstructions(e.target.value)} placeholder="Special VAS instructions" style={{ flex: 1 }} />
          <button type="submit" disabled={busy}>Queue VAS Task</button>
        </div>

        <div style={{ overflowX: 'auto' }}>
          <table className="wms-table">
            <thead>
              <tr>
                <th>VAS #</th>
                <th>Order Ref</th>
                <th>Service</th>
                <th>Units</th>
                <th>Total Fee</th>
                <th>Status</th>
                <th>Created</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {vasTasks.map((t) => (
                <tr key={t.id}>
                  <td><strong>{t.vasCode}</strong></td>
                  <td>{t.referenceOrder}</td>
                  <td>{t.serviceType}</td>
                  <td>{t.unitsToProcess}</td>
                  <td>{formatCurrencyInr(t.totalFeeInr)}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(t.status)}>{t.status}</span></td>
                  <td>{formatDateTime(t.createdAt)}</td>
                  <td>
                    <button type="button" disabled={busy || t.status === 'COMPLETED'} onClick={() => handleCompleteVasTask(t.id)}>
                      Complete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </form>
    </div>
  );
}
