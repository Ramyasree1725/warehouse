import { BarChart3, Building2, Plus } from 'lucide-react';
import { useEffect, useState } from 'react';
import { useAsyncAction } from '../hooks/useEnterpriseData';
import { enterpriseApi } from '../services/enterpriseApi';
import { formatCurrencyInr, formatInteger, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function LaborBillingTab({
  warehouses = [],
  initialPolicies = null,
  initialInvoices = null,
  initialShifts = null,
  initialLaborSummary = null,
  setToast,
}) {
  const [policies, setPolicies] = useState(initialPolicies || []);
  const [invoices, setInvoices] = useState(initialInvoices || []);
  const [shifts, setShifts] = useState(initialShifts || []);
  const [laborSummary, setLaborSummary] = useState(initialLaborSummary || null);

  // Fee policy form
  const [polWhId, setPolWhId] = useState(() => warehouses[0]?.id || 1);
  const [dailyRate, setDailyRate] = useState(0.75);
  const [inboundFee, setInboundFee] = useState(2.5);
  const [outboundFee, setOutboundFee] = useState(3.5);
  const [taxRate, setTaxRate] = useState(18);

  // Invoice form
  const [invWhId, setInvWhId] = useState(() => warehouses[0]?.id || 1);
  const [periodStart, setPeriodStart] = useState('2026-12-01');
  const [periodEnd, setPeriodEnd] = useState('2026-12-10');
  const [inboundTx, setInboundTx] = useState(12);
  const [outboundTx, setOutboundTx] = useState(20);

  // Labor shift form
  const [shiftWhId, setShiftWhId] = useState(() => warehouses[0]?.id || 1);
  const [staffEmail, setStaffEmail] = useState('staff@wms.demo');
  const [taskArea, setTaskArea] = useState('PICKING');
  const [hoursWorked, setHoursWorked] = useState(8);
  const [unitsProcessed, setUnitsProcessed] = useState(280);
  const [errorCount, setErrorCount] = useState(1);

  const loadBillingAndLabor = async () => {
    try {
      const [pols, invs, shfs, sum] = await Promise.all([
        enterpriseApi.listFeePolicies(),
        enterpriseApi.listInvoices(),
        enterpriseApi.listLaborShifts(),
        enterpriseApi.getLaborSummary(),
      ]);
      setPolicies(pols || []);
      setInvoices(invs || []);
      setShifts(shfs || []);
      setLaborSummary(sum);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load billing and labor logs');
    }
  };

  useEffect(() => {
    if (!initialPolicies && !initialInvoices && !initialShifts) {
      loadBillingAndLabor();
    }
  }, []);

  const { busy, execute } = useAsyncAction(setToast, loadBillingAndLabor);

  return (
    <div>
      <div className="card-grid">
        {[
          { label: 'Total Shifts Logged', val: formatInteger(laborSummary?.totalShifts ?? shifts.length) },
          { label: 'Total Units Processed', val: formatInteger(laborSummary?.totalUnitsProcessed ?? 0) },
          { label: 'Avg Units / Hour', val: Number(laborSummary?.avgUnitsPerHour ?? 0).toFixed(2) },
          { label: 'Invoices Generated', val: formatInteger(invoices.length) },
        ].map((c) => (
          <div key={c.label} className="panel" style={{ marginBottom: 0 }}>
            <div style={{ fontSize: 12, color: '#94a3b8' }}>{c.label}</div>
            <div style={{ fontSize: 21, fontWeight: 700, color: '#fff', marginTop: 6 }}>{c.val}</div>
          </div>
        ))}
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(380px, 1fr))', gap: 18 }}>
        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Building2 size={16} color="#60a5fa" /> Configure 3PL Storage Fee Policy
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <select value={polWhId} onChange={(e) => setPolWhId(Number(e.target.value))}>
              {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <input type="number" step="0.05" value={dailyRate} onChange={(e) => setDailyRate(Number(e.target.value))} title="Daily Rate/Unit" style={{ width: 85 }} />
            <input type="number" step="0.5" value={inboundFee} onChange={(e) => setInboundFee(Number(e.target.value))} title="Inbound Fee" style={{ width: 85 }} />
            <input type="number" step="0.5" value={outboundFee} onChange={(e) => setOutboundFee(Number(e.target.value))} title="Outbound Fee" style={{ width: 85 }} />
            <input type="number" step="1" value={taxRate} onChange={(e) => setTaxRate(Number(e.target.value))} title="GST %" style={{ width: 70 }} />
            <button
              className="btn-primary"
              disabled={busy}
              onClick={() =>
                execute(
                  () =>
                    enterpriseApi.upsertFeePolicy({
                      warehouseId: polWhId,
                      dailyUnitRate: dailyRate,
                      inboundHandlingFee: inboundFee,
                      outboundPickFee: outboundFee,
                      taxRatePercent: taxRate,
                    }),
                  'Storage fee policy saved'
                )
              }
            >
              Save Policy
            </button>
          </div>
        </div>

        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <BarChart3 size={16} color="#60a5fa" /> Generate Periodic Storage Invoice
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <select value={invWhId} onChange={(e) => setInvWhId(Number(e.target.value))}>
              {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <input type="date" value={periodStart} onChange={(e) => setPeriodStart(e.target.value)} />
            <input type="date" value={periodEnd} onChange={(e) => setPeriodEnd(e.target.value)} />
            <input type="number" min={0} value={inboundTx} onChange={(e) => setInboundTx(Number(e.target.value))} title="Inbound Tx" style={{ width: 70 }} />
            <input type="number" min={0} value={outboundTx} onChange={(e) => setOutboundTx(Number(e.target.value))} title="Outbound Tx" style={{ width: 70 }} />
            <button
              className="btn-primary"
              disabled={busy}
              onClick={() =>
                execute(
                  () =>
                    enterpriseApi.generateInvoice({
                      warehouseId: invWhId,
                      periodStart,
                      periodEnd,
                      inboundTransactions: inboundTx,
                      outboundTransactions: outboundTx,
                    }),
                  'Warehouse storage invoice issued'
                )
              }
              style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}
            >
              <Plus size={14} /> Issue Invoice
            </button>
          </div>
        </div>
      </div>

      <div className="panel table-wrap">
        <h3 style={{ marginTop: 0 }}>Warehouse Storage Invoices ({invoices.length})</h3>
        <table>
          <thead>
            <tr>
              <th>Invoice #</th>
              <th>Warehouse</th>
              <th>Billing Period</th>
              <th>Billable Units</th>
              <th>Storage</th>
              <th>Handling</th>
              <th>Tax</th>
              <th>Total</th>
              <th>Status</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {invoices.length === 0 ? (
              <tr>
                <td colSpan={10} style={{ textAlign: 'center', color: '#94a3b8' }}>No invoices generated yet.</td>
              </tr>
            ) : (
              invoices.map((inv) => (
                <tr key={inv.id}>
                  <td><strong>{inv.invoiceNumber}</strong></td>
                  <td>WH-{inv.warehouseId}</td>
                  <td>{inv.periodStart} to {inv.periodEnd}</td>
                  <td>{formatInteger(inv.billableUnits)}</td>
                  <td>{formatCurrencyInr(inv.storageSubtotal)}</td>
                  <td>{formatCurrencyInr(inv.handlingSubtotal)}</td>
                  <td>{formatCurrencyInr(inv.taxAmount)}</td>
                  <td><strong>{formatCurrencyInr(inv.totalAmount)}</strong></td>
                  <td><span className="badge" style={getStatusBadgeStyle(inv.status)}>{inv.status}</span></td>
                  <td>
                    {inv.status !== 'PAID' && (
                      <button
                        className="btn-green"
                        disabled={busy}
                        onClick={() => execute(() => enterpriseApi.markInvoicePaid(inv.id), `Marked ${inv.invoiceNumber} PAID`)}
                      >
                        Mark Paid
                      </button>
                    )}
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      <div className="panel">
        <h3 style={{ marginTop: 0 }}>Log Warehouse Labor Shift</h3>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 14 }}>
          <select value={shiftWhId} onChange={(e) => setShiftWhId(Number(e.target.value))}>
            {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
              <option key={w.id} value={w.id}>{w.code}</option>
            ))}
          </select>
          <input value={staffEmail} onChange={(e) => setStaffEmail(e.target.value)} placeholder="Staff Email" style={{ width: 170 }} />
          <select value={taskArea} onChange={(e) => setTaskArea(e.target.value)}>
            <option value="PICKING">PICKING</option>
            <option value="PACKING">PACKING</option>
            <option value="PUTAWAY">PUTAWAY</option>
            <option value="RECEIVING">RECEIVING</option>
          </select>
          <input type="number" step="0.5" min={0.5} value={hoursWorked} onChange={(e) => setHoursWorked(Number(e.target.value))} title="Hours" style={{ width: 75 }} />
          <input type="number" min={0} value={unitsProcessed} onChange={(e) => setUnitsProcessed(Number(e.target.value))} title="Units" style={{ width: 85 }} />
          <input type="number" min={0} value={errorCount} onChange={(e) => setErrorCount(Number(e.target.value))} title="Errors" style={{ width: 70 }} />
          <button
            className="btn-primary"
            disabled={busy}
            onClick={() =>
              execute(
                () =>
                  enterpriseApi.logLaborShift({
                    warehouseId: shiftWhId,
                    staffEmail,
                    taskArea,
                    hoursWorked,
                    unitsProcessed,
                    errorCount,
                  }),
                'Labor shift logged'
              )
            }
          >
            Log Shift
          </button>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Shift Code</th>
                <th>Staff</th>
                <th>Area</th>
                <th>Hours</th>
                <th>Units</th>
                <th>UPH</th>
                <th>Errors</th>
              </tr>
            </thead>
            <tbody>
              {shifts.map((s) => (
                <tr key={s.id}>
                  <td><strong>{s.shiftCode}</strong></td>
                  <td>{s.staffEmail}</td>
                  <td><span className="badge">{s.taskArea}</span></td>
                  <td>{s.hoursWorked}</td>
                  <td>{s.unitsProcessed}</td>
                  <td><strong>{s.unitsPerHour}</strong></td>
                  <td>{s.errorCount}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
