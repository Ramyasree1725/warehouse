import { useState } from 'react';
import { api } from '../services/api';

export function OperationsTab({ activeTab, data, refreshAll, setToast }) {
  // PO Form
  const [supplierId, setSupplierId] = useState(() => data.suppliers?.[0]?.id || 1);
  const [poWhId, setPoWhId] = useState(() => data.whData?.warehouses?.[0]?.id || 1);
  const [poProdId, setPoProdId] = useState(() => data.products?.[0]?.id || 1);
  const [poQty, setPoQty] = useState(50);

  // Stock Transfer Form
  const [srcWh, setSrcWh] = useState(1);
  const [dstWh, setDstWh] = useState(2);
  const [trnProd, setTrnProd] = useState(1);
  const [trnQty, setTrnQty] = useState(5);

  // Sales Order Form
  const [custId, setCustId] = useState(1);
  const [soWhId, setSoWhId] = useState(1);
  const [soProdId, setSoProdId] = useState(1);
  const [soQty, setSoQty] = useState(3);

  // Return Form
  const [retType, setRetType] = useState('CUSTOMER_RETURN');
  const [retWhId, setRetWhId] = useState(1);
  const [retProdId, setRetProdId] = useState(1);
  const [retQty, setRetQty] = useState(2);
  const [retCond, setRetCond] = useState('GOOD');

  const runAction = async (fn, successMsg) => {
    try {
      await fn();
      setToast(successMsg);
      refreshAll();
    } catch (e) {
      setToast(e?.response?.data?.message || 'Operation failed or unauthorized for your role');
    }
  };

  if (activeTab === 'purchase-orders' || activeTab === 'goods-receiving') {
    return (
      <div>
        <div className="panel">
          <h3 style={{ marginTop: 0 }}>Create Supplier Purchase Order</h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <select value={supplierId} onChange={(e) => setSupplierId(Number(e.target.value))}>
              {data.suppliers.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
            </select>
            <select value={poWhId} onChange={(e) => setPoWhId(Number(e.target.value))}>
              {(data.whData?.warehouses || []).map((w) => <option key={w.id} value={w.id}>{w.code}</option>)}
            </select>
            <select value={poProdId} onChange={(e) => setPoProdId(Number(e.target.value))}>
              {data.products.slice(0, 30).map((p) => <option key={p.id} value={p.id}>{p.sku} — {p.name}</option>)}
            </select>
            <input type="number" min={1} value={poQty} onChange={(e) => setPoQty(Number(e.target.value))} style={{ width: 80 }} />
            <button
              className="btn-primary"
              onClick={() =>
                runAction(
                  () => api.post('/purchase-orders', { supplierId, warehouseId: poWhId, items: [{ productId: poProdId, orderedQty: poQty }] }),
                  'Purchase Order submitted cleanly'
                )
              }
            >
              Submit PO
            </button>
          </div>
        </div>

        <div className="panel table-wrap">
          <h3 style={{ marginTop: 0 }}>Purchase Orders &amp; Partial Goods Receipt (GRN) ({data.pos.length})</h3>
          <table>
            <thead>
              <tr><th>PO #</th><th>Total (₹)</th><th>Status</th><th>Created By</th><th>Workflow Actions</th></tr>
            </thead>
            <tbody>
              {data.pos.map((po) => (
                <tr key={po.id}>
                  <td><strong>{po.poNumber}</strong></td>
                  <td>₹{Number(po.totalAmount).toLocaleString()}</td>
                  <td><span className="badge">{po.status}</span></td>
                  <td>{po.createdBy}</td>
                  <td style={{ display: 'flex', gap: 6 }}>
                    {(po.status === 'SUBMITTED' || po.status === 'DRAFT') && (
                      <button className="btn-green" onClick={() => runAction(() => api.patch(`/purchase-orders/${po.id}/approve`), `Approved ${po.poNumber}`)}>
                        Approve PO
                      </button>
                    )}
                    {(po.status === 'APPROVED' || po.status === 'PARTIALLY_RECEIVED') && (
                      <button
                        className="btn-primary"
                        onClick={() =>
                          runAction(
                            () => api.post('/goods-receipts', { purchaseOrderId: po.id, items: [{ productId: poProdId, acceptedQty: 10, damagedQty: 0, rejectedQty: 0, batchNumber: 'B-UI' }] }),
                            `Logged GRN (+10 units) for ${po.poNumber}`
                          )
                        }
                      >
                        Receive 10 Units (GRN)
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    );
  }

  if (activeTab === 'transfers') {
    return (
      <div>
        <div className="panel">
          <h3 style={{ marginTop: 0 }}>Inter-Warehouse Stock Transfer</h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <select value={srcWh} onChange={(e) => setSrcWh(Number(e.target.value))}>
              {(data.whData?.warehouses || []).map((w) => <option key={w.id} value={w.id}>From: {w.code}</option>)}
            </select>
            <select value={dstWh} onChange={(e) => setDstWh(Number(e.target.value))}>
              {(data.whData?.warehouses || []).map((w) => <option key={w.id} value={w.id}>To: {w.code}</option>)}
            </select>
            <select value={trnProd} onChange={(e) => setTrnProd(Number(e.target.value))}>
              {data.products.slice(0, 30).map((p) => <option key={p.id} value={p.id}>{p.sku}</option>)}
            </select>
            <input type="number" min={1} value={trnQty} onChange={(e) => setTrnQty(Number(e.target.value))} style={{ width: 80 }} />
            <button
              className="btn-primary"
              onClick={() => runAction(() => api.post('/transfers', { sourceWarehouseId: srcWh, destinationWarehouseId: dstWh, productId: trnProd, quantity: trnQty }), 'Stock transferred across warehouses')}
            >
              Execute Transfer
            </button>
          </div>
        </div>
        <div className="panel table-wrap">
          <table>
            <thead><tr><th>Transfer #</th><th>Source WH</th><th>Dest WH</th><th>Status</th></tr></thead>
            <tbody>
              {data.transfers.map((t) => (
                <tr key={t.id}><td>{t.transferNumber}</td><td>WH-{t.sourceWarehouseId}</td><td>WH-{t.destinationWarehouseId}</td><td><span className="badge">{t.status}</span></td></tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    );
  }

  if (activeTab === 'sales-orders' || activeTab === 'fulfillment') {
    const orders = data.salesData?.orders || [];
    return (
      <div>
        <div className="panel">
          <h3 style={{ marginTop: 0 }}>Create Customer Sales Order (Reserves Stock)</h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <select value={custId} onChange={(e) => setCustId(Number(e.target.value))}>
              {data.customers.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
            <select value={soWhId} onChange={(e) => setSoWhId(Number(e.target.value))}>
              {(data.whData?.warehouses || []).map((w) => <option key={w.id} value={w.id}>{w.code}</option>)}
            </select>
            <select value={soProdId} onChange={(e) => setSoProdId(Number(e.target.value))}>
              {data.products.slice(0, 30).map((p) => <option key={p.id} value={p.id}>{p.sku}</option>)}
            </select>
            <input type="number" min={1} value={soQty} onChange={(e) => setSoQty(Number(e.target.value))} style={{ width: 80 }} />
            <button
              className="btn-primary"
              onClick={() => runAction(() => api.post('/sales-orders', { customerId: custId, warehouseId: soWhId, items: [{ productId: soProdId, orderedQty: soQty }] }), 'Sales Order confirmed & inventory reserved')}
            >
              Create Sales Order
            </button>
          </div>
        </div>
        <div className="panel table-wrap">
          <table>
            <thead><tr><th>Order #</th><th>Amount</th><th>Status</th><th>Fulfillment &amp; Cancellation</th></tr></thead>
            <tbody>
              {orders.map((o) => (
                <tr key={o.id}>
                  <td><strong>{o.orderNumber}</strong></td>
                  <td>₹{Number(o.totalAmount).toLocaleString()}</td>
                  <td><span className="badge">{o.status}</span></td>
                  <td style={{ display: 'flex', gap: 6 }}>
                    {o.status === 'CONFIRMED' && (
                      <>
                        <button className="btn-green" onClick={() => runAction(() => api.post('/packing/ship', { salesOrderId: o.id, weightKg: 14.5, carrier: 'BlueDart Enterprise' }), `Packed & shipped ${o.orderNumber}`)}>
                          Pack &amp; Ship
                        </button>
                        <button className="btn-outline" onClick={() => runAction(() => api.patch(`/sales-orders/${o.id}/cancel`), `Cancelled ${o.orderNumber} & released stock`)}>
                          Cancel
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
    );
  }

  return (
    <div>
      <div className="panel">
        <h3 style={{ marginTop: 0 }}>Process Return Order</h3>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <select value={retType} onChange={(e) => setRetType(e.target.value)}>
            <option value="CUSTOMER_RETURN">CUSTOMER_RETURN</option>
            <option value="SUPPLIER_RETURN">SUPPLIER_RETURN</option>
          </select>
          <select value={retWhId} onChange={(e) => setRetWhId(Number(e.target.value))}>
            {(data.whData?.warehouses || []).map((w) => <option key={w.id} value={w.id}>{w.code}</option>)}
          </select>
          <select value={retProdId} onChange={(e) => setRetProdId(Number(e.target.value))}>
            {data.products.slice(0, 30).map((p) => <option key={p.id} value={p.id}>{p.sku}</option>)}
          </select>
          <input type="number" min={1} value={retQty} onChange={(e) => setRetQty(Number(e.target.value))} style={{ width: 80 }} />
          <select value={retCond} onChange={(e) => setRetCond(e.target.value)}>
            <option value="GOOD">GOOD (Restock)</option>
            <option value="DAMAGED">DAMAGED</option>
          </select>
          <button
            className="btn-primary"
            onClick={() => runAction(() => api.post('/returns', { returnType: retType, warehouseId: retWhId, productId: retProdId, quantity: retQty, condition: retCond, reason: 'Standard RMA' }), 'Return processed cleanly')}
          >
            Process Return
          </button>
        </div>
      </div>
      <div className="panel table-wrap">
        <table>
          <thead><tr><th>Return #</th><th>Type</th><th>Warehouse</th><th>Condition / Reason</th><th>Status</th></tr></thead>
          <tbody>
            {data.returns.map((r) => (
              <tr key={r.id}><td>{r.returnNumber}</td><td>{r.returnType}</td><td>WH-{r.warehouseId}</td><td>{r.reason}</td><td><span className="badge">{r.status}</span></td></tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
