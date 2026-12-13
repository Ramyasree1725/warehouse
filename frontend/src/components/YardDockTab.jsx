import { Calendar, Plus, Truck, Warehouse } from 'lucide-react';
import { useEffect, useState } from 'react';
import { useAsyncAction } from '../hooks/useEnterpriseData';
import { enterpriseApi } from '../services/enterpriseApi';
import { formatDateTime, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function YardDockTab({
  warehouses = [],
  initialDoors = null,
  initialAppointments = null,
  initialManifests = null,
  setToast,
}) {
  const [doors, setDoors] = useState(initialDoors || []);
  const [appointments, setAppointments] = useState(initialAppointments || []);
  const [manifests, setManifests] = useState(initialManifests || []);

  // Door form
  const [doorWhId, setDoorWhId] = useState(() => warehouses[0]?.id || 1);
  const [doorCode, setDoorCode] = useState('DOCK-A1');
  const [doorType, setDoorType] = useState('BOTH');

  // Appointment form
  const [apptDoorId, setApptDoorId] = useState('');
  const [direction, setDirection] = useState('INBOUND');
  const [carrierName, setCarrierName] = useState('BlueDart Freight');
  const [trailerNumber, setTrailerNumber] = useState('TRL-402');
  const [windowStart, setWindowStart] = useState('2026-12-20T09:00');
  const [windowEnd, setWindowEnd] = useState('2026-12-20T10:30');

  // Manifest form
  const [manWhId, setManWhId] = useState(() => warehouses[0]?.id || 1);
  const [manCarrier, setManCarrier] = useState('Delhivery Surface');
  const [vehicleNo, setVehicleNo] = useState('TS09EF4521');
  const [shipmentCount, setShipmentCount] = useState(8);
  const [weightKg, setWeightKg] = useState(320.5);

  const loadYard = async () => {
    try {
      const [doorList, apptList, manList] = await Promise.all([
        enterpriseApi.listDockDoors(),
        enterpriseApi.listDockAppointments(),
        enterpriseApi.listManifests(),
      ]);
      setDoors(doorList || []);
      setAppointments(apptList || []);
      setManifests(manList || []);
      if (doorList?.length > 0 && !apptDoorId) {
        setApptDoorId(doorList[0].id);
      }
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load yard & dock data');
    }
  };

  useEffect(() => {
    if (!initialDoors && !initialAppointments && !initialManifests) {
      loadYard();
    }
  }, []);

  const { busy, execute } = useAsyncAction(setToast, loadYard);

  return (
    <div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))', gap: 18 }}>
        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Warehouse size={16} color="#60a5fa" /> Register Dock Door
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <select value={doorWhId} onChange={(e) => setDoorWhId(Number(e.target.value))}>
              {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <input value={doorCode} onChange={(e) => setDoorCode(e.target.value)} placeholder="Door Code" style={{ width: 120 }} />
            <select value={doorType} onChange={(e) => setDoorType(e.target.value)}>
              <option value="BOTH">BOTH</option>
              <option value="INBOUND">INBOUND</option>
              <option value="OUTBOUND">OUTBOUND</option>
            </select>
            <button
              className="btn-primary"
              disabled={busy}
              onClick={() =>
                execute(
                  () => enterpriseApi.createDockDoor({ warehouseId: doorWhId, doorCode, doorType, supportsReefer: false }),
                  `Registered dock door ${doorCode}`
                )
              }
              style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}
            >
              <Plus size={14} /> Add Door
            </button>
          </div>
        </div>

        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Calendar size={16} color="#60a5fa" /> Schedule Dock Appointment
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <select value={apptDoorId} onChange={(e) => setApptDoorId(Number(e.target.value))}>
              <option value="">Select Door...</option>
              {doors.map((d) => (
                <option key={d.id} value={d.id}>{d.doorCode} ({d.doorType})</option>
              ))}
            </select>
            <select value={direction} onChange={(e) => setDirection(e.target.value)}>
              <option value="INBOUND">INBOUND</option>
              <option value="OUTBOUND">OUTBOUND</option>
            </select>
            <input value={carrierName} onChange={(e) => setCarrierName(e.target.value)} placeholder="Carrier" style={{ width: 140 }} />
            <input value={trailerNumber} onChange={(e) => setTrailerNumber(e.target.value)} placeholder="Trailer #" style={{ width: 100 }} />
            <input type="datetime-local" value={windowStart} onChange={(e) => setWindowStart(e.target.value)} />
            <input type="datetime-local" value={windowEnd} onChange={(e) => setWindowEnd(e.target.value)} />
            <button
              className="btn-primary"
              disabled={busy || !apptDoorId}
              onClick={() =>
                execute(
                  () =>
                    enterpriseApi.scheduleDockAppointment({
                      dockDoorId: Number(apptDoorId),
                      direction,
                      carrierName,
                      trailerNumber,
                      windowStart: windowStart.length === 16 ? `${windowStart}:00` : windowStart,
                      windowEnd: windowEnd.length === 16 ? `${windowEnd}:00` : windowEnd,
                    }),
                  'Dock appointment scheduled'
                )
              }
            >
              Book Slot
            </button>
          </div>
        </div>
      </div>

      <div className="panel table-wrap">
        <h3 style={{ marginTop: 0 }}>Dock Appointments ({appointments.length})</h3>
        <table>
          <thead>
            <tr>
              <th>Code</th>
              <th>Door ID</th>
              <th>Direction</th>
              <th>Carrier</th>
              <th>Trailer</th>
              <th>Window</th>
              <th>Status</th>
              <th>Workflow</th>
            </tr>
          </thead>
          <tbody>
            {appointments.length === 0 ? (
              <tr>
                <td colSpan={8} style={{ textAlign: 'center', color: '#94a3b8' }}>No dock appointments scheduled.</td>
              </tr>
            ) : (
              appointments.map((a) => (
                <tr key={a.id}>
                  <td><strong>{a.appointmentCode}</strong></td>
                  <td>Door #{a.dockDoorId}</td>
                  <td><span className="badge">{a.direction}</span></td>
                  <td>{a.carrierName}</td>
                  <td>{a.trailerNumber || '-'}</td>
                  <td>{formatDateTime(a.windowStart)} - {formatDateTime(a.windowEnd)}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(a.status)}>{a.status}</span></td>
                  <td style={{ display: 'flex', gap: 6 }}>
                    {a.status === 'SCHEDULED' && (
                      <button
                        className="btn-outline"
                        disabled={busy}
                        onClick={() => execute(() => enterpriseApi.updateDockAppointmentStatus(a.id, 'CHECKED_IN'), `Checked in ${a.appointmentCode}`)}
                      >
                        Check In
                      </button>
                    )}
                    {a.status !== 'COMPLETED' && a.status !== 'CANCELLED' && (
                      <button
                        className="btn-green"
                        disabled={busy}
                        onClick={() => execute(() => enterpriseApi.updateDockAppointmentStatus(a.id, 'COMPLETED'), `Completed ${a.appointmentCode}`)}
                      >
                        Complete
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
        <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
          <Truck size={16} color="#60a5fa" /> Create Carrier Dispatch Manifest
        </h3>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 14 }}>
          <select value={manWhId} onChange={(e) => setManWhId(Number(e.target.value))}>
            {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
              <option key={w.id} value={w.id}>{w.code}</option>
            ))}
          </select>
          <input value={manCarrier} onChange={(e) => setManCarrier(e.target.value)} placeholder="Carrier Name" style={{ width: 160 }} />
          <input value={vehicleNo} onChange={(e) => setVehicleNo(e.target.value)} placeholder="Vehicle #" style={{ width: 120 }} />
          <input type="number" min={1} value={shipmentCount} onChange={(e) => setShipmentCount(Number(e.target.value))} style={{ width: 80 }} />
          <input type="number" step="0.1" value={weightKg} onChange={(e) => setWeightKg(Number(e.target.value))} style={{ width: 95 }} />
          <button
            className="btn-primary"
            disabled={busy}
            onClick={() =>
              execute(
                () =>
                  enterpriseApi.createManifest({
                    warehouseId: manWhId,
                    carrierName: manCarrier,
                    vehicleNumber: vehicleNo,
                    shipmentCount,
                    totalWeightKg: weightKg,
                  }),
                'Carrier manifest created'
              )
            }
          >
            Issue Manifest
          </button>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Manifest #</th>
                <th>Carrier</th>
                <th>Vehicle</th>
                <th>Shipments</th>
                <th>Weight (kg)</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {manifests.map((m) => (
                <tr key={m.id}>
                  <td><strong>{m.manifestNumber}</strong></td>
                  <td>{m.carrierName}</td>
                  <td>{m.vehicleNumber || '-'}</td>
                  <td>{m.shipmentCount}</td>
                  <td>{m.totalWeightKg}</td>
                  <td><span className="badge" style={getStatusBadgeStyle(m.status)}>{m.status}</span></td>
                  <td>
                    {m.status !== 'DISPATCHED' && (
                      <button
                        className="btn-green"
                        disabled={busy}
                        onClick={() => execute(() => enterpriseApi.dispatchManifest(m.id), `Dispatched ${m.manifestNumber}`)}
                      >
                        Dispatch
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
