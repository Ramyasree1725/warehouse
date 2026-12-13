import { Activity, BarChart3, Download, RefreshCw, SlidersHorizontal } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { enterpriseApi } from '../services/enterpriseApi';
import { summarizeAbcDistribution } from '../utils/inventoryMath';
import {
  buildCsvDocument,
  formatCurrencyInr,
  formatInteger,
  formatPercent,
  getStatusBadgeStyle,
  triggerCsvDownload,
} from '../utils/wmsFormatters';

export function AnalyticsDashboardTab({ initialData = null, setToast }) {
  const [abcReport, setAbcReport] = useState(initialData?.abcReport || null);
  const [replenishment, setReplenishment] = useState(initialData?.replenishment || []);
  const [binSlotting, setBinSlotting] = useState(initialData?.binSlotting || []);
  const [agingBuckets, setAgingBuckets] = useState(initialData?.agingBuckets || []);
  const [kpis, setKpis] = useState(initialData?.kpis || null);
  const [tierFilter, setTierFilter] = useState('ALL');
  const [loading, setLoading] = useState(!initialData);

  const loadAnalytics = async () => {
    setLoading(true);
    try {
      const [abc, rep, bins, aging, snap] = await Promise.all([
        enterpriseApi.getAbcReport(),
        enterpriseApi.getReplenishment(),
        enterpriseApi.getBinSlotting(),
        enterpriseApi.getStockAging(),
        enterpriseApi.getSupplyChainKpis(),
      ]);
      setAbcReport(abc);
      setReplenishment(rep || []);
      setBinSlotting(bins || []);
      setAgingBuckets(aging || []);
      setKpis(snap);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load analytics metrics');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (!initialData) {
      loadAnalytics();
    }
  }, []);

  const abcItems = (abcReport?.items || []).filter(
    (item) => tierFilter === 'ALL' || item.classification === tierFilter
  );
  const abcChartData = summarizeAbcDistribution(abcReport?.items || []);

  const exportAbcCsv = () => {
    const csv = buildCsvDocument(
      ['SKU', 'Product', 'Category', 'Units', 'ValueINR', 'SharePct', 'CumulativePct', 'Tier'],
      abcItems.map((i) => [
        i.sku,
        i.productName,
        i.categoryName,
        i.totalUnits,
        i.inventoryValue,
        i.valueSharePercent,
        i.cumulativeSharePercent,
        i.classification,
      ])
    );
    triggerCsvDownload('wms-abc-pareto.csv', csv);
  };

  return (
    <div>
      <div className="panel" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: 8, fontSize: 18 }}>
            <Activity size={18} color="#60a5fa" /> Supply Chain &amp; Inventory Intelligence
          </h2>
          <div style={{ fontSize: 12, color: '#94a3b8', marginTop: 4 }}>
            Pareto ABC classification, EOQ replenishment planning, bin slotting utilization, and expiry aging.
          </div>
        </div>
        <div style={{ display: 'flex', gap: 8 }}>
          <button className="btn-outline" onClick={exportAbcCsv} style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
            <Download size={14} /> Export ABC CSV
          </button>
          <button className="btn-primary" onClick={loadAnalytics} disabled={loading} style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
            <RefreshCw size={14} /> {loading ? 'Refreshing...' : 'Refresh Analytics'}
          </button>
        </div>
      </div>

      <div className="card-grid">
        {[
          { label: 'Order Fill Rate', val: formatPercent(kpis?.orderFillRatePercent ?? 100) },
          { label: 'On-Time Dispatch', val: formatPercent(kpis?.onTimeDispatchPercent ?? 100) },
          { label: 'Inventory Turnover', val: `${Number(kpis?.inventoryTurnoverRatio ?? 0).toFixed(2)}x` },
          { label: 'Cycle Count Accuracy', val: formatPercent(kpis?.cycleAccuracyPercent ?? 100) },
          { label: 'Dock Completion Rate', val: formatPercent(kpis?.dockUtilizationPercent ?? 0) },
          { label: 'Quarantined Stock Value', val: formatCurrencyInr(kpis?.totalQuarantinedValue ?? 0) },
        ].map((card) => (
          <div key={card.label} className="panel" style={{ marginBottom: 0 }}>
            <div style={{ fontSize: 12, color: '#94a3b8' }}>{card.label}</div>
            <div style={{ fontSize: 21, fontWeight: 700, color: '#f8fafc', marginTop: 6 }}>{card.val}</div>
          </div>
        ))}
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))', gap: 18 }}>
        <section className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <BarChart3 size={16} color="#60a5fa" /> ABC Valuation Distribution
          </h3>
          <div style={{ height: 230 }}>
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={abcChartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                <XAxis dataKey="tier" stroke="#94a3b8" fontSize={12} />
                <YAxis stroke="#94a3b8" fontSize={12} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', color: '#f8fafc' }} />
                <Bar dataKey="value" fill="#3b82f6" radius={[5, 5, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </section>

        <section className="panel table-wrap">
          <h3 style={{ marginTop: 0 }}>Batch Expiry &amp; Stock Aging</h3>
          <table>
            <thead>
              <tr>
                <th>Aging Window</th>
                <th>SKUs</th>
                <th>Units</th>
                <th>Valuation</th>
              </tr>
            </thead>
            <tbody>
              {agingBuckets.map((bucket) => (
                <tr key={bucket.bucketLabel}>
                  <td><strong>{bucket.bucketLabel}</strong></td>
                  <td>{formatInteger(bucket.skuCount)}</td>
                  <td>{formatInteger(bucket.totalUnits)}</td>
                  <td>{formatCurrencyInr(bucket.valuation)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      </div>

      <section className="panel table-wrap">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10, marginBottom: 12 }}>
          <h3 style={{ margin: 0 }}>EOQ Replenishment Recommendations ({replenishment.length})</h3>
          <span className="badge">Prioritized by Stockout Risk &amp; Days of Cover</span>
        </div>
        <table>
          <thead>
            <tr>
              <th>Warehouse</th>
              <th>SKU</th>
              <th>Product</th>
              <th>ATP</th>
              <th>Reorder Pt</th>
              <th>Safety Stock</th>
              <th>EOQ</th>
              <th>Suggested Order</th>
              <th>Days Cover</th>
              <th>Urgency</th>
            </tr>
          </thead>
          <tbody>
            {replenishment.length === 0 ? (
              <tr>
                <td colSpan={10} style={{ color: '#94a3b8', textAlign: 'center' }}>All monitored SKUs are above reorder thresholds.</td>
              </tr>
            ) : (
              replenishment.slice(0, 20).map((r) => (
                <tr key={`${r.warehouseId}-${r.productId}`}>
                  <td>{r.warehouseCode}</td>
                  <td><strong>{r.sku}</strong></td>
                  <td>{r.productName}</td>
                  <td>{r.availableToPromise}</td>
                  <td>{r.reorderPoint}</td>
                  <td>{r.safetyStock}</td>
                  <td>{r.economicOrderQty}</td>
                  <td><strong>{r.suggestedOrderQty}</strong></td>
                  <td>{r.estimatedDaysOfCover} d</td>
                  <td><span className="badge" style={getStatusBadgeStyle(r.urgency)}>{r.urgency}</span></td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </section>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(420px, 1fr))', gap: 18 }}>
        <section className="panel table-wrap">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <h3 style={{ margin: 0 }}>ABC SKU Breakdown ({abcItems.length})</h3>
            <select value={tierFilter} onChange={(e) => setTierFilter(e.target.value)}>
              <option value="ALL">All Tiers</option>
              <option value="CLASS_A">Class A</option>
              <option value="CLASS_B">Class B</option>
              <option value="CLASS_C">Class C</option>
            </select>
          </div>
          <table>
            <thead>
              <tr>
                <th>SKU</th>
                <th>Product</th>
                <th>Units</th>
                <th>Value</th>
                <th>Cum %</th>
                <th>Class</th>
              </tr>
            </thead>
            <tbody>
              {abcItems.slice(0, 15).map((item) => (
                <tr key={item.productId}>
                  <td><strong>{item.sku}</strong></td>
                  <td>{item.productName}</td>
                  <td>{formatInteger(item.totalUnits)}</td>
                  <td>{formatCurrencyInr(item.inventoryValue)}</td>
                  <td>{formatPercent(item.cumulativeSharePercent)}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(item.classification)}>{item.classification}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>

        <section className="panel table-wrap">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <SlidersHorizontal size={16} color="#60a5fa" /> Bin Slotting Utilization ({binSlotting.length})
          </h3>
          <table>
            <thead>
              <tr>
                <th>Warehouse</th>
                <th>Bin</th>
                <th>Load</th>
                <th>Util %</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {binSlotting.slice(0, 15).map((bin) => (
                <tr key={bin.binCode}>
                  <td>{bin.warehouseCode}</td>
                  <td><strong>{bin.binCode}</strong></td>
                  <td>{bin.currentUnits} / {bin.maxCapacity}</td>
                  <td>{formatPercent(bin.utilizationPercent)}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(bin.loadStatus)}>{bin.loadStatus}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      </div>
    </div>
  );
}
