import { ClipboardCheck, DollarSign, Plus, RefreshCw, Wrench } from 'lucide-react';
import { useEffect, useState } from 'react';
import { extendedWmsApi } from '../services/extendedWmsApi';
import { formatCurrencyInr, formatDateTime, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function RmaInspectionTab({
  warehouses = [],
  products = [],
  suppliers = [],
  initialOverview = null,
  initialOrders = null,
  initialRefurbishments = null,
  initialClaims = null,
  setToast,
}) {
  const [overview, setOverview] = useState(initialOverview);
  const [orders, setOrders] = useState(initialOrders || []);
  const [refurbishments, setRefurbishments] = useState(initialRefurbishments || []);
  const [claims, setClaims] = useState(initialClaims || []);
  const [selectedRma, setSelectedRma] = useState(null);
  const [busy, setBusy] = useState(false);

  // Create RMA form
  const [whId, setWhId] = useState(() => warehouses[0]?.id || 1);
  const [customerRef, setCustomerRef] = useState('Apex Retail Distributors');
  const [salesOrderRef, setSalesOrderRef] = useState('SO-2026-441');
  const [returnReason, setReturnReason] = useState('Outer carton crushed in transit; unit check required');
  const [productId, setProductId] = useState(() => products[0]?.id || 1);
  const [qty, setQty] = useState(3);
  const [serialNo, setSerialNo] = useState('SN-998120');

  // Grading controls
  const [grade, setGrade] = useState('GRADE_C_REFURBISHABLE');
  const [defectNotes, setDefectNotes] = useState('Minor bezel scratch, power test passes');

  // Claim settle controls
  const [supplierId, setSupplierId] = useState(() => suppliers[0]?.id || 1);
  const [creditNoteRef, setCreditNoteRef] = useState('CN-VND-2026-88');

  const loadRmaData = async () => {
    setBusy(true);
    try {
      const [ov, ordList, rfbList, clmList] = await Promise.all([
        extendedWmsApi.getRmaOverview(),
        extendedWmsApi.listRmaOrders(),
        extendedWmsApi.listRefurbishments(),
        extendedWmsApi.listVendorClaims(),
      ]);
      setOverview(ov || null);
      setOrders(ordList || []);
      setRefurbishments(rfbList || []);
      setClaims(clmList || []);
      if (selectedRma?.order?.id) {
        const refreshed = await extendedWmsApi.getRmaOrder(selectedRma.order.id);
        setSelectedRma(refreshed);
      }
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load RMA inspection data');
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    if (!initialOrders && !initialRefurbishments && !initialClaims) {
      loadRmaData();
    }
  }, []);

  const handleCreateRma = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const detail = await extendedWmsApi.createRmaOrder({
        warehouseId: Number(whId),
        customerReference: customerRef,
        salesOrderReference: salesOrderRef,
        returnReason,
        items: [
          {
            productId: Number(productId),
            quantity: Number(qty),
            serialNumber: serialNo,
          },
        ],
      });
      setSelectedRma(detail);
      if (setToast) setToast(`Created RMA inspection ${detail?.order?.rmaCode}`);
      await loadRmaData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to create RMA order');
    } finally {
      setBusy(false);
    }
  };

  const handleInspectRma = async (id) => {
    setBusy(true);
    try {
      const detail = await extendedWmsApi.getRmaOrder(id);
      setSelectedRma(detail);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to fetch RMA detail');
    } finally {
      setBusy(false);
    }
  };

  const handleGradeItem = async (itemId) => {
    if (!selectedRma?.order?.id) return;
    setBusy(true);
    try {
      const updated = await extendedWmsApi.gradeRmaItem(selectedRma.order.id, {
        itemId,
        grade,
        defectNotes,
        estimatedRepairCostInr: 180,
      });
      setSelectedRma(updated);
      if (setToast) setToast(`Graded item as ${grade}`);
      await loadRmaData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to grade RMA item');
    } finally {
      setBusy(false);
    }
  };

  const handleCompleteRefurb = async (woId, targetStatus) => {
    setBusy(true);
    try {
      await extendedWmsApi.completeRefurbishment(woId, {
        targetStatus,
        actualRepairCostInr: 145,
        technicianNotes: 'Bench QA verified',
      });
      if (setToast) setToast(`Refurbishment updated to ${targetStatus}`);
      await loadRmaData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to update refurbishment');
    } finally {
      setBusy(false);
    }
  };

  const handleFileClaim = async (item) => {
    if (!selectedRma?.order?.id) return;
    setBusy(true);
    try {
      await extendedWmsApi.createVendorClaim({
        supplierId: Number(supplierId),
        rmaOrderId: selectedRma.order.id,
        rmaItemId: item.id,
        claimedAmountInr: Math.max(100, Number(item.estimatedRecoveryInr || 500)),
      });
      if (setToast) setToast('Submitted vendor recovery claim');
      await loadRmaData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to submit vendor claim');
    } finally {
      setBusy(false);
    }
  };

  const handleSettleClaim = async (claim) => {
    setBusy(true);
    try {
      await extendedWmsApi.settleVendorClaim(claim.id, {
        status: 'APPROVED_CREDIT_NOTE',
        approvedAmountInr: Number(claim.claimedAmountInr),
        creditNoteReference: creditNoteRef,
      });
      if (setToast) setToast('Settled vendor credit note');
      await loadRmaData();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to settle claim');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Total RMA Orders</div>
          <div style={{ fontSize: 24, fontWeight: 700 }}>{overview?.totalRmaOrders ?? orders.length}</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Open Refurbishments</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#fbbf24' }}>{overview?.openRefurbishments ?? 0}</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Total Recovery Value</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#34d399' }}>
            {formatCurrencyInr(overview?.totalRecoveryValueInr ?? 0)}
          </div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Approved Vendor Credits</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#60a5fa' }}>
            {formatCurrencyInr(overview?.totalApprovedVendorCreditsInr ?? 0)}
          </div>
        </div>
      </div>

      <form className="panel" onSubmit={handleCreateRma}>
        <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
          <ClipboardCheck size={16} color="#60a5fa" /> Intake Reverse-Logistics RMA Order
        </h3>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 8 }}>
          <select value={whId} onChange={(e) => setWhId(Number(e.target.value))}>
            {(warehouses.length ? warehouses : [{ id: 1, code: 'WH-MAIN' }]).map((w) => (
              <option key={w.id} value={w.id}>{w.code}</option>
            ))}
          </select>
          <input value={customerRef} onChange={(e) => setCustomerRef(e.target.value)} placeholder="Customer" required />
          <input value={salesOrderRef} onChange={(e) => setSalesOrderRef(e.target.value)} placeholder="Sales Order Ref" />
          <select value={productId} onChange={(e) => setProductId(Number(e.target.value))}>
            {(products.length ? products : [{ id: 1, sku: 'SKU-001', name: 'Default Item' }]).map((p) => (
              <option key={p.id} value={p.id}>{p.sku} - {p.name}</option>
            ))}
          </select>
          <input type="number" min="1" value={qty} onChange={(e) => setQty(e.target.value)} placeholder="Qty" />
          <input value={serialNo} onChange={(e) => setSerialNo(e.target.value)} placeholder="Serial #" />
        </div>
        <input
          value={returnReason}
          onChange={(e) => setReturnReason(e.target.value)}
          placeholder="Return reason"
          style={{ width: '100%', marginTop: 8 }}
          required
        />
        <div style={{ display: 'flex', gap: 8, marginTop: 12 }}>
          <button type="submit" disabled={busy} style={{ display: 'inline-flex', gap: 6, alignItems: 'center' }}>
            <Plus size={14} /> Log Return for Inspection
          </button>
          <button type="button" onClick={loadRmaData} disabled={busy} style={{ display: 'inline-flex', gap: 6, alignItems: 'center' }}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>
      </form>

      <div className="panel">
        <h3 style={{ marginTop: 0 }}>RMA Inspection Queue ({orders.length})</h3>
        <div style={{ overflowX: 'auto' }}>
          <table className="wms-table">
            <thead>
              <tr>
                <th>RMA #</th>
                <th>Customer</th>
                <th>Status</th>
                <th>Inspected</th>
                <th>Recovery Value</th>
                <th>Created</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {orders.map((o) => (
                <tr key={o.id}>
                  <td><strong>{o.rmaCode}</strong></td>
                  <td>{o.customerReference}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(o.status)}>{o.status}</span></td>
                  <td>{o.totalUnitsInspected} / {o.totalUnitsExpected}</td>
                  <td>{formatCurrencyInr(o.totalRecoveryValueInr)}</td>
                  <td>{formatDateTime(o.createdAt)}</td>
                  <td><button type="button" onClick={() => handleInspectRma(o.id)}>Inspect</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {selectedRma && (
        <div className="panel">
          <h3 style={{ marginTop: 0 }}>Inspecting {selectedRma.order?.rmaCode}</h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
            <select value={grade} onChange={(e) => setGrade(e.target.value)}>
              <option value="GRADE_A_NEW_SEALED">GRADE_A_NEW_SEALED</option>
              <option value="GRADE_B_MINOR_COSMETIC">GRADE_B_MINOR_COSMETIC</option>
              <option value="GRADE_C_REFURBISHABLE">GRADE_C_REFURBISHABLE</option>
              <option value="GRADE_D_DEFECTIVE_SCRAP">GRADE_D_DEFECTIVE_SCRAP</option>
            </select>
            <input value={defectNotes} onChange={(e) => setDefectNotes(e.target.value)} placeholder="Defect notes" style={{ flex: 1 }} />
            <select value={supplierId} onChange={(e) => setSupplierId(Number(e.target.value))}>
              {(suppliers.length ? suppliers : [{ id: 1, name: 'Default Supplier' }]).map((s) => (
                <option key={s.id} value={s.id}>{s.name}</option>
              ))}
            </select>
          </div>

          <div style={{ overflowX: 'auto' }}>
            <table className="wms-table">
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>Serial</th>
                  <th>Qty</th>
                  <th>Grade</th>
                  <th>Disposition</th>
                  <th>Recovery</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {(selectedRma.items || []).map((item) => (
                  <tr key={item.id}>
                    <td><strong>{item.sku}</strong></td>
                    <td>{item.serialNumber || '-'}</td>
                    <td>{item.quantity}</td>
                    <td>{item.grade || 'UNGRADED'}</td>
                    <td><span className="badge" style={getStatusBadgeStyle(item.disposition)}>{item.disposition}</span></td>
                    <td>{formatCurrencyInr(item.estimatedRecoveryInr)}</td>
                    <td style={{ display: 'flex', gap: 6 }}>
                      <button type="button" disabled={busy || Boolean(item.grade)} onClick={() => handleGradeItem(item.id)}>
                        Apply Grade
                      </button>
                      <button type="button" disabled={busy} onClick={() => handleFileClaim(item)}>
                        File Claim
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))', gap: 18 }}>
        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Wrench size={16} color="#fbbf24" /> Refurbishment Work Orders ({refurbishments.length})
          </h3>
          <div style={{ overflowX: 'auto' }}>
            <table className="wms-table">
              <thead>
                <tr>
                  <th>WO #</th>
                  <th>SKU</th>
                  <th>Qty</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {refurbishments.map((wo) => (
                  <tr key={wo.id}>
                    <td><strong>{wo.workOrderCode}</strong></td>
                    <td>{wo.sku}</td>
                    <td>{wo.quantity}</td>
                    <td><span className="badge" style={getStatusBadgeStyle(wo.status)}>{wo.status}</span></td>
                    <td style={{ display: 'flex', gap: 6 }}>
                      <button type="button" disabled={busy || wo.status === 'QA_PASSED'} onClick={() => handleCompleteRefurb(wo.id, 'QA_PASSED')}>
                        QA Pass
                      </button>
                      <button type="button" disabled={busy || wo.status === 'FAILED_TO_SCRAP'} onClick={() => handleCompleteRefurb(wo.id, 'FAILED_TO_SCRAP')}>
                        Scrap
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <DollarSign size={16} color="#34d399" /> Vendor Recovery Claims ({claims.length})
          </h3>
          <input
            value={creditNoteRef}
            onChange={(e) => setCreditNoteRef(e.target.value)}
            placeholder="Credit Note Ref"
            style={{ width: '100%', marginBottom: 8 }}
          />
          <div style={{ overflowX: 'auto' }}>
            <table className="wms-table">
              <thead>
                <tr>
                  <th>Claim #</th>
                  <th>Claimed</th>
                  <th>Approved</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {claims.map((c) => (
                  <tr key={c.id}>
                    <td><strong>{c.claimCode}</strong></td>
                    <td>{formatCurrencyInr(c.claimedAmountInr)}</td>
                    <td>{formatCurrencyInr(c.approvedAmountInr)}</td>
                    <td><span className="badge" style={getStatusBadgeStyle(c.status)}>{c.status}</span></td>
                    <td>
                      <button type="button" disabled={busy || c.status === 'APPROVED_CREDIT_NOTE'} onClick={() => handleSettleClaim(c)}>
                        Approve Credit
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
