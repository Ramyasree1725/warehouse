import {
  Activity, ArrowLeftRight, BarChart3, Box, Boxes, Building2, Calendar, ClipboardCheck, ClipboardList,
  Compass, Download, FileText, Hammer, Layers, LogOut, Package, RotateCcw, ShieldAlert, ShieldCheck,
  ShoppingCart, SlidersHorizontal, Thermometer, Truck, Users, Warehouse
} from 'lucide-react';
import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { AnalyticsDashboardTab } from '../components/AnalyticsDashboardTab';
import { CartonizationFreightTab } from '../components/CartonizationFreightTab';
import { ColdChainMonitorTab } from '../components/ColdChainMonitorTab';
import { ControlTowerTab } from '../components/ControlTowerTab';
import { CrossDockTab } from '../components/CrossDockTab';
import { CycleCountTab } from '../components/CycleCountTab';
import { KittingVasTab } from '../components/KittingVasTab';
import { LaborBillingTab } from '../components/LaborBillingTab';
import { LotTraceabilityTab } from '../components/LotTraceabilityTab';
import { OperationsTab } from '../components/OperationsTab';
import { QualityComplianceTab } from '../components/QualityComplianceTab';
import { RmaInspectionTab } from '../components/RmaInspectionTab';
import { ShipmentComplianceTab } from '../components/ShipmentComplianceTab';
import { SlottingOptimizationTab } from '../components/SlottingOptimizationTab';
import { WavePutawayTab } from '../components/WavePutawayTab';
import { YardDockTab } from '../components/YardDockTab';
import { useAuth } from '../context/AuthContext';
import { api } from '../services/api';

const SIDEBAR_ITEMS = [
  { key: 'dashboard', label: 'Dashboard', icon: BarChart3 },
  { key: 'control-tower', label: 'Control Tower', icon: Activity },
  { key: 'analytics', label: 'Analytics & EOQ', icon: Activity },
  { key: 'warehouses', label: 'Warehouses & Bins', icon: Warehouse },
  { key: 'products', label: 'Products & Categories', icon: Package },
  { key: 'inventory', label: 'Inventory & Ledger', icon: Boxes },
  { key: 'slotting', label: 'Slotting Optimizer', icon: Compass },
  { key: 'cycle-counts', label: 'Cycle Counts', icon: ClipboardList },
  { key: 'purchase-orders', label: 'Purchase Orders & GRN', icon: ShoppingCart },
  { key: 'cross-dock', label: 'Cross-Docking', icon: ArrowLeftRight },
  { key: 'waves', label: 'Wave & Putaway', icon: Layers },
  { key: 'kitting-vas', label: 'Kitting & VAS', icon: Hammer },
  { key: 'cartonization', label: 'Cartonization & Freight', icon: Box },
  { key: 'transfers', label: 'Stock Transfers', icon: ArrowLeftRight },
  { key: 'sales-orders', label: 'Sales & Fulfillment', icon: Truck },
  { key: 'yard-dock', label: 'Yard & Dock Doors', icon: Calendar },
  { key: 'cold-chain', label: 'Cold Chain & Hazmat', icon: Thermometer },
  { key: 'returns', label: 'Returns Management', icon: RotateCcw },
  { key: 'rma-inspection', label: 'RMA Inspection & Refurb', icon: ClipboardCheck },
  { key: 'quality-alerts', label: 'QA Holds & Alerts', icon: ShieldCheck },
  { key: 'traceability', label: 'Lot & Serial Recall', icon: Package },
  { key: 'billing-labor', label: '3PL Billing & Labor', icon: FileText },
  { key: 'tracking-rules', label: 'Tracking & Rules', icon: SlidersHorizontal },
  { key: 'suppliers', label: 'Suppliers & Customers', icon: Building2 },
  { key: 'audit', label: 'Users & Audit Logs', icon: ShieldAlert },
];

export function WmsWorkspace() {
  const { user, logoutSession } = useAuth();
  const navigate = useNavigate();
  const [tab, setTab] = useState('dashboard');
  const [search, setSearch] = useState('');
  const [toast, setToast] = useState('');

  const [state, setState] = useState({
    dash: null,
    whData: null,
    products: [],
    categories: [],
    suppliers: [],
    customers: [],
    invData: null,
    pos: [],
    transfers: [],
    salesData: null,
    returns: [],
    auditLogs: [],
  });

  // New Product form
  const [sku, setSku] = useState('');
  const [prodName, setProdName] = useState('');
  const [catId, setCatId] = useState(1);

  const loadAll = async () => {
    const [dash, wh, prods, cats, sups, custs, inv, pos, trns, sales, rets] = await Promise.all([
      api.get('/reports/dashboard'),
      api.get('/warehouses'),
      api.get('/products'),
      api.get('/categories'),
      api.get('/suppliers'),
      api.get('/customers'),
      api.get('/inventory'),
      api.get('/purchase-orders'),
      api.get('/transfers'),
      api.get('/sales-orders'),
      api.get('/returns'),
    ]);
    let audits = [];
    try { audits = (await api.get('/audit-logs')).data.data; } catch { /* non-manager roles skip */ }

    setState({
      dash: dash.data.data,
      whData: wh.data.data,
      products: prods.data.data,
      categories: cats.data.data,
      suppliers: sups.data.data,
      customers: custs.data.data,
      invData: inv.data.data,
      pos: pos.data.data,
      transfers: trns.data.data,
      salesData: sales.data.data,
      returns: rets.data.data,
      auditLogs: audits,
    });
  };

  useEffect(() => { loadAll(); }, []);

  const downloadCsv = async () => {
    const r = await api.get('/reports/export-csv', { responseType: 'blob' });
    const url = URL.createObjectURL(r.data);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'wms-inventory-report.csv';
    a.click();
  };

  const kpis = state.dash?.kpis || {};
  const filteredProds = state.products.filter(
    (p) => !search || p.sku.toLowerCase().includes(search.toLowerCase()) || p.name.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <div className="wms-layout">
      <aside className="wms-sidebar">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, paddingBottom: 16, borderBottom: '1px solid #1e293b', marginBottom: 10 }}>
          <Boxes color="#60a5fa" />
          <div>
            <div style={{ fontWeight: 800, fontSize: 15, color: '#fff' }}>WMS ENTERPRISE</div>
            <div style={{ fontSize: 10, color: '#60a5fa' }}>SPRING BOOT • MYSQL 8</div>
          </div>
        </div>
        {SIDEBAR_ITEMS.map((item) => {
          const Icon = item.icon;
          return (
            <button key={item.key} onClick={() => setTab(item.key)} className={`nav-btn ${tab === item.key ? 'active' : ''}`}>
              <Icon size={16} /> {item.label}
            </button>
          );
        })}
      </aside>

      <div className="wms-main">
        <header className="wms-topbar">
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search SKU or product..." style={{ width: 230 }} />
            {toast && <span className="badge" style={{ background: '#172554', color: '#93c5fd' }}>{toast}</span>}
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <button onClick={downloadCsv} className="btn-outline" style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
              <Download size={14} /> Export CSV
            </button>
            <div style={{ fontSize: 12, color: '#cbd5e1' }}>
              <strong>{user?.fullName}</strong> <span className="badge">{user?.roles?.join(', ')}</span>
            </div>
            <button
              onClick={() => { logoutSession(); navigate('/'); }}
              className="btn-outline"
              style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}
            >
              <LogOut size={14} /> Logout
            </button>
          </div>
        </header>

        <main className="wms-content">
          {tab === 'dashboard' && (
            <>
              <div className="card-grid">
                {[
                  { label: 'Total Warehouses', val: kpis.totalWarehouses ?? 0 },
                  { label: 'Total Products (SKUs)', val: kpis.totalProducts ?? 0 },
                  { label: 'Inventory Units', val: Number(kpis.totalInventoryQty ?? 0).toLocaleString() },
                  { label: 'Inventory Valuation', val: `₹${Number(kpis.totalValuation ?? 0).toLocaleString()}` },
                  { label: 'Pending Purchase Orders', val: kpis.pendingPurchaseOrders ?? 0 },
                  { label: 'Pending Sales Orders', val: kpis.pendingSalesOrders ?? 0 },
                  { label: 'Low-Stock Alerts', val: kpis.lowStockCount ?? 0 },
                ].map((c) => (
                  <div key={c.label} className="panel" style={{ marginBottom: 0 }}>
                    <div style={{ fontSize: 12, color: '#94a3b8' }}>{c.label}</div>
                    <div style={{ fontSize: 22, fontWeight: 700, color: '#fff', marginTop: 6 }}>{c.val}</div>
                  </div>
                ))}
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))', gap: 18 }}>
                <section className="panel">
                  <h3 style={{ marginTop: 0 }}>Warehouse Capacity Utilization</h3>
                  <div style={{ height: 240 }}>
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={state.dash?.warehousePerformance || []}>
                        <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                        <XAxis dataKey="warehouse" stroke="#94a3b8" fontSize={12} />
                        <YAxis stroke="#94a3b8" fontSize={12} />
                        <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', color: '#f8fafc' }} />
                        <Bar dataKey="units" fill="#3b82f6" radius={[5, 5, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                </section>

                <section className="panel table-wrap">
                  <h3 style={{ marginTop: 0 }}><ClipboardList size={16} style={{ verticalAlign: 'middle' }} /> Recent Inventory Movements</h3>
                  <table>
                    <thead><tr><th>Type</th><th>Delta</th><th>Balance</th><th>Reference</th></tr></thead>
                    <tbody>
                      {(state.dash?.recentMovements || []).slice(0, 7).map((m) => (
                        <tr key={m.id}>
                          <td><span className="badge">{m.movementType}</span></td>
                          <td style={{ color: m.qtyDelta >= 0 ? '#34d399' : '#fb7185' }}>{m.qtyDelta >= 0 ? `+${m.qtyDelta}` : m.qtyDelta}</td>
                          <td>{m.balanceAfter}</td>
                          <td>{m.referenceNumber}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </section>
              </div>
            </>
          )}

          {tab === 'warehouses' && (
            <div className="panel table-wrap">
              <h3 style={{ marginTop: 0 }}>Warehouses ({state.whData?.warehouses?.length || 0}) &amp; Storage Bins ({state.whData?.bins?.length || 0})</h3>
              <table>
                <thead><tr><th>Code</th><th>Name</th><th>City</th><th>Capacity</th><th>Status</th></tr></thead>
                <tbody>
                  {(state.whData?.warehouses || []).map((w) => (
                    <tr key={w.id}><td><strong>{w.code}</strong></td><td>{w.name}</td><td>{w.city}</td><td>{w.capacityUnits}</td><td><span className="badge">{w.active ? 'ACTIVE' : 'INACTIVE'}</span></td></tr>
                  ))}
                </tbody>
              </table>
              <h4 style={{ marginTop: 18 }}>Sample Bin Hierarchy Locations</h4>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                {(state.whData?.bins || []).slice(0, 15).map((b) => (
                  <span key={b.id} className="badge">{b.locationCode}</span>
                ))}
              </div>
            </div>
          )}

          {tab === 'products' && (
            <>
              <div className="panel">
                <h3 style={{ marginTop: 0 }}>Register Product (Unique SKU &amp; Barcode Guarded)</h3>
                <form
                  onSubmit={async (e) => {
                    e.preventDefault();
                    try {
                      await api.post('/products', { sku, name: prodName, categoryId: catId, purchasePrice: 450, sellingPrice: 650, reorderLevel: 15 });
                      setSku(''); setProdName(''); setToast('Product registered cleanly'); loadAll();
                    } catch (err) { setToast(err?.response?.data?.message || 'Error adding product'); }
                  }}
                  style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}
                >
                  <input required placeholder="SKU (WMS-SKU-9001)" value={sku} onChange={(e) => setSku(e.target.value)} />
                  <input required placeholder="Product Name" value={prodName} onChange={(e) => setProdName(e.target.value)} />
                  <select value={catId} onChange={(e) => setCatId(Number(e.target.value))}>
                    {state.categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                  </select>
                  <button type="submit" className="btn-primary">+ Add Product</button>
                </form>
              </div>
              <div className="panel table-wrap">
                <h3 style={{ marginTop: 0 }}>Catalog ({filteredProds.length} of {state.products.length} Products • {state.categories.length} Categories)</h3>
                <table>
                  <thead><tr><th>SKU</th><th>Barcode</th><th>Name</th><th>Category</th><th>Buy ₹</th><th>Sell ₹</th><th>Reorder</th></tr></thead>
                  <tbody>
                    {filteredProds.slice(0, 25).map((p) => (
                      <tr key={p.id}>
                        <td><strong>{p.sku}</strong></td><td>{p.barcode || '-'}</td><td>{p.name}</td><td>{p.categoryName}</td>
                        <td>₹{p.purchasePrice}</td><td>₹{p.sellingPrice}</td><td>{p.reorderLevel}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}

          {tab === 'inventory' && (
            <div className="panel table-wrap">
              <h3 style={{ marginTop: 0 }}>Warehouse-Wise Inventory &amp; Available-to-Promise (ATP)</h3>
              <table>
                <thead><tr><th>Warehouse</th><th>SKU</th><th>Product</th><th>Bin</th><th>On Hand</th><th>Reserved</th><th>ATP</th><th>Valuation ₹</th></tr></thead>
                <tbody>
                  {(state.invData?.items || []).map((i) => (
                    <tr key={i.id}>
                      <td>{i.warehouseCode}</td><td><strong>{i.sku}</strong></td><td>{i.productName}</td><td>{i.binCode}</td>
                      <td>{i.quantityOnHand}</td><td>{i.quantityReserved}</td>
                      <td style={{ color: i.availableToPromise <= i.reorderLevel ? '#fb7185' : '#34d399', fontWeight: 700 }}>{i.availableToPromise}</td>
                      <td>₹{Number(i.valuation).toLocaleString()}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {(tab === 'purchase-orders' || tab === 'transfers' || tab === 'sales-orders' || tab === 'returns') && (
            <OperationsTab activeTab={tab} data={state} refreshAll={loadAll} setToast={setToast} />
          )}

          {tab === 'suppliers' && (
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 18 }}>
              <div className="panel table-wrap">
                <h3 style={{ marginTop: 0 }}>Suppliers ({state.suppliers.length})</h3>
                <table>
                  <thead><tr><th>Name</th><th>Company</th><th>GSTIN</th></tr></thead>
                  <tbody>{state.suppliers.map((s) => <tr key={s.id}><td>{s.name}</td><td>{s.companyName}</td><td>{s.gstin}</td></tr>)}</tbody>
                </table>
              </div>
              <div className="panel table-wrap">
                <h3 style={{ marginTop: 0 }}>Customers ({state.customers.length})</h3>
                <table>
                  <thead><tr><th>Name</th><th>Email</th></tr></thead>
                  <tbody>{state.customers.map((c) => <tr key={c.id}><td>{c.name}</td><td>{c.email}</td></tr>)}</tbody>
                </table>
              </div>
            </div>
          )}

          {tab === 'analytics' && <AnalyticsDashboardTab setToast={setToast} />}

          {tab === 'cycle-counts' && (
            <CycleCountTab
              warehouses={state.whData?.warehouses || []}
              products={state.products}
              setToast={setToast}
              refreshAll={loadAll}
            />
          )}

          {tab === 'waves' && (
            <WavePutawayTab
              warehouses={state.whData?.warehouses || []}
              products={state.products}
              salesOrders={state.salesData?.orders || []}
              setToast={setToast}
              refreshAll={loadAll}
            />
          )}

          {tab === 'yard-dock' && (
            <YardDockTab
              warehouses={state.whData?.warehouses || []}
              setToast={setToast}
            />
          )}

          {tab === 'quality-alerts' && (
            <QualityComplianceTab
              warehouses={state.whData?.warehouses || []}
              products={state.products}
              setToast={setToast}
              refreshAll={loadAll}
            />
          )}

          {tab === 'traceability' && (
            <LotTraceabilityTab
              warehouses={state.whData?.warehouses || []}
              products={state.products}
              setToast={setToast}
            />
          )}

          {tab === 'billing-labor' && (
            <LaborBillingTab
              warehouses={state.whData?.warehouses || []}
              setToast={setToast}
            />
          )}

          {tab === 'tracking-rules' && (
            <ShipmentComplianceTab
              warehouses={state.whData?.warehouses || []}
              setToast={setToast}
            />
          )}

          {tab === 'control-tower' && (
            <ControlTowerTab
              warehouses={state.whData?.warehouses || []}
              onNavigateTab={setTab}
              setToast={setToast}
            />
          )}

          {tab === 'cross-dock' && (
            <CrossDockTab
              warehouses={state.whData?.warehouses || []}
              products={state.products}
              setToast={setToast}
            />
          )}

          {tab === 'cold-chain' && (
            <ColdChainMonitorTab
              warehouses={state.whData?.warehouses || []}
              setToast={setToast}
            />
          )}

          {tab === 'slotting' && (
            <SlottingOptimizationTab
              warehouses={state.whData?.warehouses || []}
              products={state.products}
              setToast={setToast}
            />
          )}

          {tab === 'cartonization' && (
            <CartonizationFreightTab
              warehouses={state.whData?.warehouses || []}
              products={state.products}
              setToast={setToast}
            />
          )}

          {tab === 'rma-inspection' && (
            <RmaInspectionTab
              warehouses={state.whData?.warehouses || []}
              products={state.products}
              suppliers={state.suppliers}
              setToast={setToast}
            />
          )}

          {tab === 'kitting-vas' && (
            <KittingVasTab
              warehouses={state.whData?.warehouses || []}
              products={state.products}
              setToast={setToast}
            />
          )}

          {tab === 'audit' && (
            <div className="panel table-wrap">
              <h3 style={{ marginTop: 0 }}><Users size={16} style={{ verticalAlign: 'middle' }} /> Security Audit Trail ({state.auditLogs.length})</h3>
              <table>
                <thead><tr><th>Actor</th><th>Action</th><th>Entity</th><th>Details</th></tr></thead>
                <tbody>
                  {state.auditLogs.map((a) => (
                    <tr key={a.id}><td>{a.actorEmail}</td><td><span className="badge">{a.action}</span></td><td>{a.entityType}</td><td>{a.description}</td></tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </main>
      </div>
    </div>
  );
}
