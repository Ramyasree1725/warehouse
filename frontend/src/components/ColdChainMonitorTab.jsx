import { Flame, Plus, RefreshCw, ShieldAlert, Thermometer } from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';
import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { extendedWmsApi } from '../services/extendedWmsApi';
import { formatDateTime, formatPercent, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function ColdChainMonitorTab({
  warehouses = [],
  initialOverview = null,
  initialZones = null,
  initialReadings = null,
  initialExcursions = null,
  initialPermits = null,
  setToast,
}) {
  const [overview, setOverview] = useState(initialOverview);
  const [zones, setZones] = useState(initialZones || []);
  const [summaries, setSummaries] = useState([]);
  const [readings, setReadings] = useState(initialReadings || []);
  const [excursions, setExcursions] = useState(initialExcursions || []);
  const [permits, setPermits] = useState(initialPermits || []);
  const [busy, setBusy] = useState(false);

  // Zone rule form
  const [zoneWhId, setZoneWhId] = useState(() => warehouses[0]?.id || 1);
  const [zoneCode, setZoneCode] = useState('PHARMA-COLD-01');
  const [thermalBand, setThermalBand] = useState('CHILLED_PHARMA');
  const [minTemp, setMinTemp] = useState(2);
  const [maxTemp, setMaxTemp] = useState(8);
  const [sensorDeviceId, setSensorDeviceId] = useState('IOT-TEMP-101');

  // Reading ingest form
  const [selectedZoneId, setSelectedZoneId] = useState('');
  const [observedTemp, setObservedTemp] = useState(5.4);
  const [observedHumidity, setObservedHumidity] = useState(46.0);
  const [durationMinutes, setDurationMinutes] = useState(5);

  // Hazmat permit form
  const [permitWhId, setPermitWhId] = useState(() => warehouses[0]?.id || 1);
  const [permitZone, setPermitZone] = useState('HAZ-BAY-A');
  const [permitNumber, setPermitNumber] = useState('HZM-2026-881');
  const [hazmatClass, setHazmatClass] = useState('CLASS_9_LITHIUM_BATTERIES');
  const [unNumber, setUnNumber] = useState('UN3480');
  const [maxKg, setMaxKg] = useState(5000);
  const [fireSuppression, setFireSuppression] = useState('FM-200 Clean Agent + Foam');
  const [validUntil, setValidUntil] = useState('2027-12-31');

  // CAPA resolution note
  const [capaNotes, setCapaNotes] = useState('Door seal inspected; thermal curtain replaced and lot integrity verified.');

  const loadAllColdChain = async () => {
    setBusy(true);
    try {
      const [ov, zn, sumList, rds, exc, prm] = await Promise.all([
        extendedWmsApi.getColdChainOverview(),
        extendedWmsApi.listColdChainZones(),
        extendedWmsApi.getColdChainZoneSummaries(),
        extendedWmsApi.listSensorReadings(),
        extendedWmsApi.listThermalExcursions(false),
        extendedWmsApi.listHazmatPermits(),
      ]);
      setOverview(ov || null);
      setZones(zn || []);
      setSummaries(sumList || []);
      setReadings(rds || []);
      setExcursions(exc || []);
      setPermits(prm || []);
      if (zn?.length > 0 && !selectedZoneId) {
        setSelectedZoneId(zn[0].id);
      }
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load cold-chain telemetry');
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    if (!initialZones && !initialReadings && !initialExcursions && !initialPermits) {
      loadAllColdChain();
    }
  }, []);

  const handleSaveZoneRule = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await extendedWmsApi.upsertColdChainZone({
        warehouseId: Number(zoneWhId),
        zoneCode,
        thermalBand,
        minTempCelsius: Number(minTemp),
        maxTempCelsius: Number(maxTemp),
        minHumidityPct: 30,
        maxHumidityPct: 65,
        maxExcursionMinutes: 15,
        autoQuarantineOnBreach: true,
        sensorDeviceId,
      });
      if (setToast) setToast(`Saved thermal zone rule ${zoneCode}`);
      await loadAllColdChain();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to save thermal zone rule');
    } finally {
      setBusy(false);
    }
  };

  const handleIngestReading = async (e) => {
    e.preventDefault();
    if (!selectedZoneId) return;
    setBusy(true);
    try {
      await extendedWmsApi.ingestSensorReading({
        zoneRuleId: Number(selectedZoneId),
        temperatureCelsius: Number(observedTemp),
        humidityPct: Number(observedHumidity),
        batteryPct: 96,
        observedDurationMinutes: Number(durationMinutes),
      });
      if (setToast) setToast('Sensor telemetry reading recorded');
      await loadAllColdChain();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to ingest sensor reading');
    } finally {
      setBusy(false);
    }
  };

  const handleResolveExcursion = async (excursionId, targetState) => {
    setBusy(true);
    try {
      await extendedWmsApi.resolveThermalExcursion(excursionId, {
        targetState,
        capaNotes,
      });
      if (setToast) setToast(`Excursion updated to ${targetState}`);
      await loadAllColdChain();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to update excursion');
    } finally {
      setBusy(false);
    }
  };

  const handleAddPermit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await extendedWmsApi.registerHazmatPermit({
        warehouseId: Number(permitWhId),
        zoneCode: permitZone,
        permitNumber,
        hazmatClass,
        unNumber,
        maxAuthorizedKg: Number(maxKg),
        currentStoredKg: 0,
        fireSuppressionType: fireSuppression,
        validUntil,
      });
      if (setToast) setToast(`Registered hazmat permit ${permitNumber}`);
      await loadAllColdChain();
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Failed to register hazmat permit');
    } finally {
      setBusy(false);
    }
  };

  const chartData = useMemo(() => {
    return [...readings]
      .slice(0, 20)
      .reverse()
      .map((r, idx) => ({
        point: r.zoneCode ? `${r.zoneCode}#${idx + 1}` : `#${idx + 1}`,
        temperature: Number(r.temperatureCelsius),
        humidity: Number(r.humidityPct),
      }));
  }, [readings]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Monitored Thermal Zones</div>
          <div style={{ fontSize: 24, fontWeight: 700 }}>{overview?.monitoredZones ?? zones.length}</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Open Thermal Excursions</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#f87171' }}>{overview?.openExcursions ?? 0}</div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Thermal Compliance</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#34d399' }}>
            {formatPercent(overview?.overallCompliancePercent ?? 100)}
          </div>
        </div>
        <div className="panel">
          <div style={{ fontSize: 12, color: '#94a3b8' }}>Active Hazmat Permits</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: '#fbbf24' }}>{overview?.activeHazmatPermits ?? permits.length}</div>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(340px, 1fr))', gap: 18 }}>
        <form className="panel" onSubmit={handleSaveZoneRule}>
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Thermometer size={16} color="#38bdf8" /> Configure Thermal Zone Rule
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <select value={zoneWhId} onChange={(e) => setZoneWhId(Number(e.target.value))}>
              {(warehouses.length ? warehouses : [{ id: 1, code: 'WH-MAIN' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <input value={zoneCode} onChange={(e) => setZoneCode(e.target.value)} placeholder="Zone Code" required />
            <select value={thermalBand} onChange={(e) => setThermalBand(e.target.value)}>
              <option value="CHILLED_PHARMA">CHILLED_PHARMA</option>
              <option value="DEEP_FROZEN">DEEP_FROZEN</option>
              <option value="CRYOGENIC_ULTRA_LOW">CRYOGENIC_ULTRA_LOW</option>
              <option value="CONTROLLED_AMBIENT">CONTROLLED_AMBIENT</option>
              <option value="DRY_AMBIENT">DRY_AMBIENT</option>
            </select>
            <input value={sensorDeviceId} onChange={(e) => setSensorDeviceId(e.target.value)} placeholder="Sensor ID" required />
            <input type="number" step="0.5" value={minTemp} onChange={(e) => setMinTemp(e.target.value)} placeholder="Min °C" />
            <input type="number" step="0.5" value={maxTemp} onChange={(e) => setMaxTemp(e.target.value)} placeholder="Max °C" />
          </div>
          <button type="submit" disabled={busy} style={{ marginTop: 12, display: 'inline-flex', gap: 6, alignItems: 'center' }}>
            <Plus size={14} /> Save Thermal Rule
          </button>
        </form>

        <form className="panel" onSubmit={handleIngestReading}>
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <ShieldAlert size={16} color="#fbbf24" /> Ingest IoT Sensor Reading
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <select value={selectedZoneId} onChange={(e) => setSelectedZoneId(e.target.value)}>
              <option value="">Select Monitored Zone</option>
              {zones.map((z) => (
                <option key={z.id} value={z.id}>{z.zoneCode} ({z.minTempCelsius}°C..{z.maxTempCelsius}°C)</option>
              ))}
            </select>
            <input type="number" step="0.1" value={observedTemp} onChange={(e) => setObservedTemp(e.target.value)} placeholder="Temp °C" />
            <input type="number" step="0.5" value={observedHumidity} onChange={(e) => setObservedHumidity(e.target.value)} placeholder="Humidity %" />
            <input type="number" min="1" value={durationMinutes} onChange={(e) => setDurationMinutes(e.target.value)} placeholder="Duration (min)" />
          </div>
          <div style={{ display: 'flex', gap: 8, marginTop: 12 }}>
            <button type="submit" disabled={busy || !selectedZoneId}>Record Telemetry</button>
            <button type="button" onClick={loadAllColdChain} disabled={busy} style={{ display: 'inline-flex', gap: 6, alignItems: 'center' }}>
              <RefreshCw size={14} /> Refresh
            </button>
          </div>
        </form>
      </div>

      <div className="panel">
        <h3 style={{ marginTop: 0 }}>Temperature & Humidity Telemetry Stream</h3>
        <div style={{ width: '100%', height: 240 }}>
          <ResponsiveContainer>
            <LineChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="point" stroke="#94a3b8" fontSize={11} />
              <YAxis stroke="#94a3b8" fontSize={11} />
              <Tooltip />
              <Line type="monotone" dataKey="temperature" stroke="#38bdf8" strokeWidth={2} name="Temp (°C)" />
              <Line type="monotone" dataKey="humidity" stroke="#34d399" strokeWidth={2} name="Humidity (%)" />
            </LineChart>
          </ResponsiveContainer>
        </div>
      </div>

      {summaries.length > 0 && (
        <div className="panel">
          <h3 style={{ marginTop: 0 }}>Mean Kinetic Temperature (MKT) Zone Summaries</h3>
          <div style={{ overflowX: 'auto' }}>
            <table className="wms-table">
              <thead>
                <tr>
                  <th>Zone</th>
                  <th>Band</th>
                  <th>Readings</th>
                  <th>Avg °C</th>
                  <th>Min / Max °C</th>
                  <th>MKT °C</th>
                  <th>Breaches</th>
                </tr>
              </thead>
              <tbody>
                {summaries.map((s) => (
                  <tr key={s.zoneRuleId}>
                    <td><strong>{s.zoneCode}</strong></td>
                    <td>{s.thermalBand}</td>
                    <td>{s.readingCount}</td>
                    <td>{s.avgTemperatureCelsius}</td>
                    <td>{s.minObservedCelsius} / {s.maxObservedCelsius}</td>
                    <td><strong>{s.meanKineticTempCelsius}</strong></td>
                    <td>{s.breachCount}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <div className="panel">
        <h3 style={{ marginTop: 0 }}>Thermal Excursion Log ({excursions.length})</h3>
        <input
          value={capaNotes}
          onChange={(e) => setCapaNotes(e.target.value)}
          placeholder="CAPA disposition notes"
          style={{ width: '100%', marginBottom: 10 }}
        />
        <div style={{ overflowX: 'auto' }}>
          <table className="wms-table">
            <thead>
              <tr>
                <th>Code</th>
                <th>Zone</th>
                <th>Severity</th>
                <th>State</th>
                <th>Peak °C</th>
                <th>Duration</th>
                <th>Detected</th>
                <th>Disposition</th>
              </tr>
            </thead>
            <tbody>
              {excursions.map((ex) => (
                <tr key={ex.id}>
                  <td><strong>{ex.excursionCode}</strong></td>
                  <td>{ex.zoneCode}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(ex.severity)}>{ex.severity}</span></td>
                  <td><span className="badge" style={getStatusBadgeStyle(ex.state)}>{ex.state}</span></td>
                  <td>{ex.peakTempCelsius}°C</td>
                  <td>{ex.durationMinutes} min</td>
                  <td>{formatDateTime(ex.detectedAt)}</td>
                  <td style={{ display: 'flex', gap: 6 }}>
                    <button type="button" disabled={busy} onClick={() => handleResolveExcursion(ex.id, 'DISPOSITIONED_RELEASED')}>
                      Release Lot
                    </button>
                    <button type="button" disabled={busy} onClick={() => handleResolveExcursion(ex.id, 'DISPOSITIONED_SCRAPPED')}>
                      Scrap Lot
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <form className="panel" onSubmit={handleAddPermit}>
        <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
          <Flame size={16} color="#fb923c" /> Hazmat Storage Permits ({permits.length})
        </h3>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 8, marginBottom: 12 }}>
          <select value={permitWhId} onChange={(e) => setPermitWhId(Number(e.target.value))}>
            {(warehouses.length ? warehouses : [{ id: 1, code: 'WH-MAIN' }]).map((w) => (
              <option key={w.id} value={w.id}>{w.code}</option>
            ))}
          </select>
          <input value={permitZone} onChange={(e) => setPermitZone(e.target.value)} placeholder="Zone" required />
          <input value={permitNumber} onChange={(e) => setPermitNumber(e.target.value)} placeholder="Permit #" required />
          <select value={hazmatClass} onChange={(e) => setHazmatClass(e.target.value)}>
            <option value="CLASS_9_LITHIUM_BATTERIES">CLASS_9_LITHIUM_BATTERIES</option>
            <option value="CLASS_3_FLAMMABLE_LIQUID">CLASS_3_FLAMMABLE_LIQUID</option>
            <option value="CLASS_2_GASES">CLASS_2_GASES</option>
            <option value="CLASS_5_OXIDIZER">CLASS_5_OXIDIZER</option>
            <option value="CLASS_8_CORROSIVE">CLASS_8_CORROSIVE</option>
          </select>
          <input value={unNumber} onChange={(e) => setUnNumber(e.target.value)} placeholder="UN Number" required />
          <input type="number" min="1" value={maxKg} onChange={(e) => setMaxKg(e.target.value)} placeholder="Max Kg" />
          <input value={fireSuppression} onChange={(e) => setFireSuppression(e.target.value)} placeholder="Fire Suppression" />
          <input type="date" value={validUntil} onChange={(e) => setValidUntil(e.target.value)} />
        </div>
        <button type="submit" disabled={busy}>Register Hazmat Permit</button>

        <div style={{ overflowX: 'auto', marginTop: 12 }}>
          <table className="wms-table">
            <thead>
              <tr>
                <th>Permit #</th>
                <th>Zone</th>
                <th>Hazmat Class</th>
                <th>UN #</th>
                <th>Capacity (kg)</th>
                <th>Valid Until</th>
                <th>Compliance</th>
              </tr>
            </thead>
            <tbody>
              {permits.map((p) => (
                <tr key={p.id}>
                  <td><strong>{p.permitNumber}</strong></td>
                  <td>{p.zoneCode}</td>
                  <td>{p.hazmatClass}</td>
                  <td>{p.unNumber}</td>
                  <td>{p.currentStoredKg} / {p.maxAuthorizedKg}</td>
                  <td>{p.validUntil}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(p.complianceState)}>{p.complianceState}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </form>
    </div>
  );
}
