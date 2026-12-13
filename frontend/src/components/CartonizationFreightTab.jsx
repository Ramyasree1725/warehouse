import { Box, CheckCircle, DollarSign, PackageCheck, Plus, RefreshCw, Truck } from 'lucide-react';
import { useEffect, useState } from 'react';
import { extendedWmsApi } from '../services/extendedWmsApi';
import { formatCurrencyInr, formatPercent, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function CartonizationFreightTab({
  warehouses = [],
  products = [],
  initialCartons = null,
  initialPlans = null,
  initialRateCards = null,
  setToast,
}) {
  const [cartons, setCartons] = useState(initialCartons || []);
  const [plans, setPlans] = useState(initialPlans || []);
  const [rateCards, setRateCards] = useState(initialRateCards || []);
  const [selectedPlanDetail, setSelectedPlanDetail] = useState(null);
  const [busy, setBusy] = useState(false);

  // Carton form
  const [cartonCode, setCartonCode] = useState('BOX-MED-40');
  const [cartonType, setCartonType] = useState('CORRUGATED_SINGLE_WALL');
  const [innerL, setInnerL] = useState(45);
  const [innerW, setInnerW] = useState(35);
  const [innerH, setInnerH] = useState(30);
  const [maxPayload, setMaxPayload] = useState(20);
  const [unitCost, setUnitCost] = useState(42);

  // Pack simulator form
  const [whId, setWhId] = useState(() => warehouses[0]?.id || 1);
  const [orderRef, setOrderRef] = useState('SO-PACK-901');
  const [skuInput, setSkuInput] = useState(() => products[0]?.sku || 'SKU-ELX-101');
  const [packQty, setPackQty] = useState(12);
  const [itemL, setItemL] = useState(18);
  const [itemW, setItemW] = useState(14);
  const [itemH, setItemH] = useState(10);
  const [itemWt, setItemWt] = useState(1.2);

  // Rate card form
  const [carrierCode, setCarrierCode] = useState('BDART');
  const [carrierName, setCarrierName] = useState('BlueDart Air & Surface');
  const [serviceTier, setServiceTier] = useState('EXPRESS_NEXT_DAY');
  const [originZone, setOriginZone] = useState('SOUTH-HYD');
  const [destZone, setDestZone] = useState('WEST-BOM');
  const [baseCharge, setBaseCharge] = useState(180);
  const [perKgRate, setPerKgRate] = useState(45);

  const loadAllFreight = async () => {
    setBusy(true);
    try {
      const [cList, pList, rList] = await Promise.all([
        extendedWmsApi.listCartons(),
        extendedWmsApi.listCartonizationPlans(),
        extendedWmsApi.listCarrierRateCards(),
      ]);
      setCartons(cList || []);
      setPlans(pList || []);
      setRateCards(rList || []);
      if (selectedPlanDetail?.plan?.id) {
        const refreshed = await extendedWmsApi.getCartonizationPlan(selectedPlanDetail.plan.id);
        setSelectedPlanDetail(refreshed);
      }
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load cartonization & freight data');
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    if (!initialCartons && !initialPlans && !initialRateCards) {
      loadAllFreight();
    }
  }, []);

  const handleSaveCarton = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await extendedWmsApi.upsertCarton({
        cartonCode,
        cartonType,
        innerLengthCm: Number(innerL),
        innerWidthCm: Number(innerW),
        innerHeightCm: Number(innerH),
        tareWeightKg: 0.45,
        maxPayloadKg: Number(maxPayload),
        unitCostInr: Number(unitCost),
        active: true,
      });
      if (setToast) setToast(`Saved carton specification ${cartonCode}`);
      await loadAllFreight();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to save carton');
    } finally {
      setBusy(false);
    }
  };

  const handleRunPacking = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const detail = await extendedWmsApi.computeCartonizationPlan({
        warehouseId: Number(whId),
        orderReference: orderRef,
        dimDivisor: 5000,
        items: [
          {
            sku: skuInput,
            quantity: Number(packQty),
            lengthCm: Number(itemL),
            widthCm: Number(itemW),
            heightCm: Number(itemH),
            unitWeightKg: Number(itemWt),
          },
        ],
      });
      setSelectedPlanDetail(detail);
      if (setToast) setToast(`Computed ${detail?.plan?.totalBoxes ?? 0} packed cartons`);
      await loadAllFreight();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Cartonization simulation failed');
    } finally {
      setBusy(false);
    }
  };

  const handleCreateRateCard = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await extendedWmsApi.createCarrierRateCard({
        carrierCode,
        carrierName,
        serviceTier,
        originZone,
        destinationZone: destZone,
        baseChargeInr: Number(baseCharge),
        perKgRateInr: Number(perKgRate),
        fuelSurchargePct: 12.5,
        dimDivisor: 5000,
        transitDays: 2,
      });
      if (setToast) setToast(`Added carrier rate card for ${carrierName}`);
      await loadAllFreight();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to create rate card');
    } finally {
      setBusy(false);
    }
  };

  const handleRateShop = async (planId) => {
    setBusy(true);
    try {
      await extendedWmsApi.rateShopPlan({
        planId,
        originZone,
        destinationZone: destZone,
      });
      const detail = await extendedWmsApi.getCartonizationPlan(planId);
      setSelectedPlanDetail(detail);
      if (setToast) setToast('Carrier quotes generated');
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Rate shopping failed');
    } finally {
      setBusy(false);
    }
  };

  const handleSelectQuote = async (quoteId) => {
    setBusy(true);
    try {
      await extendedWmsApi.selectFreightQuote(quoteId);
      if (setToast) setToast('Selected winning carrier freight quote');
      await loadAllFreight();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to lock freight quote');
    } finally {
      setBusy(false);
    }
  };

  const handleInspectPlan = async (planId) => {
    setBusy(true);
    try {
      const detail = await extendedWmsApi.getCartonizationPlan(planId);
      setSelectedPlanDetail(detail);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load cartonization plan');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(340px, 1fr))', gap: 18 }}>
        <form className="panel" onSubmit={handleSaveCarton}>
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Box size={16} color="#60a5fa" /> Shipping Carton Catalog ({cartons.length})
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <input value={cartonCode} onChange={(e) => setCartonCode(e.target.value)} placeholder="Carton Code" required />
            <select value={cartonType} onChange={(e) => setCartonType(e.target.value)}>
              <option value="CORRUGATED_SINGLE_WALL">CORRUGATED_SINGLE_WALL</option>
              <option value="DOUBLE_WALL_HEAVY">DOUBLE_WALL_HEAVY</option>
              <option value="POLY_MAILER">POLY_MAILER</option>
              <option value="INSULATED_COLD_BOX">INSULATED_COLD_BOX</option>
              <option value="EURO_PALLET_MASTER">EURO_PALLET_MASTER</option>
            </select>
            <input type="number" min="5" value={innerL} onChange={(e) => setInnerL(e.target.value)} placeholder="Length cm" />
            <input type="number" min="5" value={innerW} onChange={(e) => setInnerW(e.target.value)} placeholder="Width cm" />
            <input type="number" min="2" value={innerH} onChange={(e) => setInnerH(e.target.value)} placeholder="Height cm" />
            <input type="number" min="1" value={maxPayload} onChange={(e) => setMaxPayload(e.target.value)} placeholder="Max Kg" />
            <input type="number" min="1" value={unitCost} onChange={(e) => setUnitCost(e.target.value)} placeholder="Unit Cost INR" />
          </div>
          <button type="submit" disabled={busy} style={{ marginTop: 12, display: 'inline-flex', gap: 6, alignItems: 'center' }}>
            <Plus size={14} /> Save Carton
          </button>
        </form>

        <form className="panel" onSubmit={handleRunPacking}>
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <PackageCheck size={16} color="#34d399" /> 3D Cartonization Packing Simulator
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <select value={whId} onChange={(e) => setWhId(Number(e.target.value))}>
              {(warehouses.length ? warehouses : [{ id: 1, code: 'WH-MAIN' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <input value={orderRef} onChange={(e) => setOrderRef(e.target.value)} placeholder="Order Ref" required />
            <input value={skuInput} onChange={(e) => setSkuInput(e.target.value)} placeholder="SKU" required />
            <input type="number" min="1" value={packQty} onChange={(e) => setPackQty(e.target.value)} placeholder="Qty" />
            <input type="number" min="1" value={itemL} onChange={(e) => setItemL(e.target.value)} placeholder="Item L cm" />
            <input type="number" min="1" value={itemW} onChange={(e) => setItemW(e.target.value)} placeholder="Item W cm" />
            <input type="number" min="1" value={itemH} onChange={(e) => setItemH(e.target.value)} placeholder="Item H cm" />
            <input type="number" step="0.1" value={itemWt} onChange={(e) => setItemWt(e.target.value)} placeholder="Unit Wt kg" />
          </div>
          <div style={{ display: 'flex', gap: 8, marginTop: 12 }}>
            <button type="submit" disabled={busy}>Compute Optimal Packing</button>
            <button type="button" onClick={loadAllFreight} disabled={busy} style={{ display: 'inline-flex', gap: 4, alignItems: 'center' }}>
              <RefreshCw size={14} /> Refresh
            </button>
          </div>
        </form>
      </div>

      <form className="panel" onSubmit={handleCreateRateCard}>
        <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
          <Truck size={16} color="#fbbf24" /> Carrier Rate Cards ({rateCards.length})
        </h3>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 8, marginBottom: 12 }}>
          <input value={carrierCode} onChange={(e) => setCarrierCode(e.target.value)} placeholder="Carrier Code" required />
          <input value={carrierName} onChange={(e) => setCarrierName(e.target.value)} placeholder="Carrier Name" required />
          <select value={serviceTier} onChange={(e) => setServiceTier(e.target.value)}>
            <option value="GROUND_ECONOMY">GROUND_ECONOMY</option>
            <option value="EXPRESS_NEXT_DAY">EXPRESS_NEXT_DAY</option>
            <option value="AIR_PRIORITY">AIR_PRIORITY</option>
            <option value="LTL_PALLET_FREIGHT">LTL_PALLET_FREIGHT</option>
            <option value="TEMPERATURE_CONTROLLED_LINEHAUL">TEMPERATURE_CONTROLLED_LINEHAUL</option>
          </select>
          <input value={originZone} onChange={(e) => setOriginZone(e.target.value)} placeholder="Origin Zone" required />
          <input value={destZone} onChange={(e) => setDestZone(e.target.value)} placeholder="Dest Zone" required />
          <input type="number" min="10" value={baseCharge} onChange={(e) => setBaseCharge(e.target.value)} placeholder="Base INR" />
          <input type="number" min="1" value={perKgRate} onChange={(e) => setPerKgRate(e.target.value)} placeholder="Per Kg INR" />
        </div>
        <button type="submit" disabled={busy}>Add Carrier Rate Card</button>
      </form>

      <div className="panel">
        <h3 style={{ marginTop: 0 }}>Computed Cartonization Plans ({plans.length})</h3>
        <div style={{ overflowX: 'auto' }}>
          <table className="wms-table">
            <thead>
              <tr>
                <th>Plan</th>
                <th>Order Ref</th>
                <th>Boxes</th>
                <th>Gross / DIM (kg)</th>
                <th>Billable (kg)</th>
                <th>Avg Fill</th>
                <th>Pack Cost</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {plans.map((p) => (
                <tr key={p.id}>
                  <td><strong>{p.planCode}</strong></td>
                  <td>{p.orderReference}</td>
                  <td>{p.totalBoxes} ({p.totalUnits} units)</td>
                  <td>{p.totalGrossWeightKg} / {p.totalDimWeightKg}</td>
                  <td><strong>{p.billableWeightKg}</strong></td>
                  <td>{formatPercent(p.averageFillPct)}</td>
                  <td>{formatCurrencyInr(p.packagingMaterialCostInr)}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(p.status)}>{p.status}</span></td>
                  <td style={{ display: 'flex', gap: 6 }}>
                    <button type="button" onClick={() => handleInspectPlan(p.id)}>Inspect</button>
                    <button type="button" onClick={() => handleRateShop(p.id)} disabled={busy}>Rate Shop</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {selectedPlanDetail && (
        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <DollarSign size={16} color="#34d399" />
            Plan Breakdown: {selectedPlanDetail.plan?.planCode}
          </h3>
          <div style={{ overflowX: 'auto', marginBottom: 14 }}>
            <table className="wms-table">
              <thead>
                <tr>
                  <th>Box #</th>
                  <th>Carton</th>
                  <th>Items Packed</th>
                  <th>Units</th>
                  <th>Gross / DIM (kg)</th>
                  <th>Volume Fill</th>
                </tr>
              </thead>
              <tbody>
                {(selectedPlanDetail.boxes || []).map((b) => (
                  <tr key={b.id}>
                    <td>#{b.boxSequence}</td>
                    <td><strong>{b.cartonCode}</strong></td>
                    <td>{b.itemSummary}</td>
                    <td>{b.unitCount}</td>
                    <td>{b.grossWeightKg} / {b.dimWeightKg}</td>
                    <td>{formatPercent(b.volumeFillPct)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <h4 style={{ marginBottom: 8 }}>Carrier Freight Quotes ({selectedPlanDetail.quotes?.length || 0})</h4>
          <div style={{ overflowX: 'auto' }}>
            <table className="wms-table">
              <thead>
                <tr>
                  <th>Quote #</th>
                  <th>Carrier</th>
                  <th>Service Tier</th>
                  <th>Billable (kg)</th>
                  <th>Base</th>
                  <th>Fuel</th>
                  <th>Total Freight</th>
                  <th>Transit</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {(selectedPlanDetail.quotes || []).map((q) => (
                  <tr key={q.id}>
                    <td><strong>{q.quoteCode}</strong></td>
                    <td>{q.carrierName}</td>
                    <td>{q.serviceTier}</td>
                    <td>{q.billableWeightKg}</td>
                    <td>{formatCurrencyInr(q.baseFreightInr)}</td>
                    <td>{formatCurrencyInr(q.fuelSurchargeInr)}</td>
                    <td><strong>{formatCurrencyInr(q.totalFreightInr)}</strong></td>
                    <td>{q.estimatedTransitDays}d</td>
                    <td><span className="badge" style={getStatusBadgeStyle(q.status)}>{q.status}</span></td>
                    <td>
                      <button type="button" disabled={busy || q.status === 'SELECTED'} onClick={() => handleSelectQuote(q.id)}>
                        <CheckCircle size={13} /> Select
                      </button>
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
