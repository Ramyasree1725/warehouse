import { ShieldCheck, SlidersHorizontal, Truck } from 'lucide-react';
import { useEffect, useState } from 'react';
import { useAsyncAction } from '../hooks/useEnterpriseData';
import { enterpriseApi } from '../services/enterpriseApi';
import { formatDateTime, getStatusBadgeStyle } from '../utils/wmsFormatters';

export function ShipmentComplianceTab({
  warehouses = [],
  initialEvents = null,
  initialChecklists = null,
  initialRules = null,
  setToast,
}) {
  const [events, setEvents] = useState(initialEvents || []);
  const [checklists, setChecklists] = useState(initialChecklists || []);
  const [rules, setRules] = useState(initialRules || []);

  // Tracking form
  const [trackingNo, setTrackingNo] = useState('TRK-10001');
  const [milestone, setMilestone] = useState('HUB_SCAN');
  const [facility, setFacility] = useState('Hyderabad Linehaul Hub');
  const [remarks, setRemarks] = useState('Scanned onto regional carrier');

  // Compliance form
  const [compWhId, setCompWhId] = useState(() => warehouses[0]?.id || 1);
  const [domain, setDomain] = useState('SAFETY');
  const [compTitle, setCompTitle] = useState('Fire Lane & Forklift Safety Audit');
  const [score, setScore] = useState(96);

  // Automation rule form
  const [ruleCode, setRuleCode] = useState('RULE-AUTO-REORDER');
  const [ruleName, setRuleName] = useState('Auto Escalate Low ATP');
  const [triggerEvent, setTriggerEvent] = useState('STOCK_ADJUSTED');
  const [conditionExpr, setConditionExpr] = useState('atp <= safetyStock');
  const [actionType, setActionType] = useState('CREATE_CRITICAL_ALERT');

  const loadData = async () => {
    try {
      const [evList, chkList, ruleList] = await Promise.all([
        enterpriseApi.listTrackingEvents(),
        enterpriseApi.listChecklists(),
        enterpriseApi.listAutomationRules(),
      ]);
      setEvents(evList || []);
      setChecklists(chkList || []);
      setRules(ruleList || []);
    } catch (err) {
      if (setToast) setToast(err?.response?.data?.message || 'Unable to load tracking and compliance logs');
    }
  };

  useEffect(() => {
    if (!initialEvents && !initialChecklists && !initialRules) {
      loadData();
    }
  }, []);

  const { busy, execute } = useAsyncAction(setToast, loadData);

  return (
    <div>
      <div className="panel">
        <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
          <Truck size={16} color="#60a5fa" /> Shipment Milestone Tracker ({events.length})
        </h3>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 14 }}>
          <input value={trackingNo} onChange={(e) => setTrackingNo(e.target.value)} placeholder="Tracking #" style={{ width: 130 }} />
          <select value={milestone} onChange={(e) => setMilestone(e.target.value)}>
            <option value="PICKED">PICKED</option>
            <option value="PACKED">PACKED</option>
            <option value="HUB_SCAN">HUB_SCAN</option>
            <option value="OUT_FOR_DELIVERY">OUT_FOR_DELIVERY</option>
            <option value="DELIVERED">DELIVERED</option>
          </select>
          <input value={facility} onChange={(e) => setFacility(e.target.value)} placeholder="Facility" style={{ width: 180 }} />
          <input value={remarks} onChange={(e) => setRemarks(e.target.value)} placeholder="Remarks" style={{ width: 200 }} />
          <button
            className="btn-primary"
            disabled={busy}
            onClick={() =>
              execute(
                () => enterpriseApi.recordTrackingEvent({ trackingNumber: trackingNo, milestone, facilityLocation: facility, remarks }),
                `Milestone ${milestone} logged for ${trackingNo}`
              )
            }
          >
            Log Milestone
          </button>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Tracking #</th>
                <th>Milestone</th>
                <th>Facility</th>
                <th>Remarks</th>
                <th>Occurred At</th>
              </tr>
            </thead>
            <tbody>
              {events.map((ev) => (
                <tr key={ev.id}>
                  <td><strong>{ev.trackingNumber}</strong></td>
                  <td><span className="badge">{ev.milestone}</span></td>
                  <td>{ev.facilityLocation}</td>
                  <td>{ev.remarks || '-'}</td>
                  <td>{formatDateTime(ev.occurredAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(420px, 1fr))', gap: 18 }}>
        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <ShieldCheck size={16} color="#34d399" /> Compliance Audit Checklists ({checklists.length})
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 14 }}>
            <select value={compWhId} onChange={(e) => setCompWhId(Number(e.target.value))}>
              {(warehouses.length > 0 ? warehouses : [{ id: 1, code: 'WH-HYD' }]).map((w) => (
                <option key={w.id} value={w.id}>{w.code}</option>
              ))}
            </select>
            <select value={domain} onChange={(e) => setDomain(e.target.value)}>
              <option value="SAFETY">SAFETY</option>
              <option value="ISO_9001">ISO_9001</option>
              <option value="COLD_CHAIN">COLD_CHAIN</option>
              <option value="HAZMAT">HAZMAT</option>
            </select>
            <input value={compTitle} onChange={(e) => setCompTitle(e.target.value)} placeholder="Checklist Title" style={{ width: 190 }} />
            <input type="number" min={0} max={100} value={score} onChange={(e) => setScore(Number(e.target.value))} style={{ width: 70 }} />
            <button
              className="btn-primary"
              disabled={busy}
              onClick={() =>
                execute(
                  () => enterpriseApi.createChecklist({ warehouseId: compWhId, auditDomain: domain, title: compTitle, scorePercent: score, findings: 'Routine inspection' }),
                  'Compliance audit logged'
                )
              }
            >
              Log Audit
            </button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Domain</th>
                  <th>Title</th>
                  <th>Score</th>
                  <th>Result</th>
                </tr>
              </thead>
              <tbody>
                {checklists.map((c) => (
                  <tr key={c.id}>
                    <td><strong>{c.checklistCode}</strong></td>
                    <td>{c.auditDomain}</td>
                    <td>{c.title}</td>
                    <td>{c.scorePercent}%</td>
                    <td><span className="badge" style={getStatusBadgeStyle(c.passed ? 'COMPLETED' : 'CRITICAL')}>{c.passed ? 'PASSED' : 'FAILED'}</span></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="panel">
          <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <SlidersHorizontal size={16} color="#60a5fa" /> WMS Automation Rules ({rules.length})
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 14 }}>
            <input value={ruleCode} onChange={(e) => setRuleCode(e.target.value)} placeholder="Rule Code" style={{ width: 140 }} />
            <input value={ruleName} onChange={(e) => setRuleName(e.target.value)} placeholder="Rule Name" style={{ width: 170 }} />
            <input value={conditionExpr} onChange={(e) => setConditionExpr(e.target.value)} placeholder="Condition" style={{ width: 150 }} />
            <button
              className="btn-primary"
              disabled={busy}
              onClick={() =>
                execute(
                  () =>
                    enterpriseApi.upsertAutomationRule({
                      ruleCode,
                      name: ruleName,
                      triggerEvent,
                      conditionExpr,
                      actionType,
                      enabled: true,
                    }),
                  'Automation rule saved'
                )
              }
            >
              Save Rule
            </button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Rule Code</th>
                  <th>Name</th>
                  <th>Trigger</th>
                  <th>Runs</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {rules.map((r) => (
                  <tr key={r.id}>
                    <td><strong>{r.ruleCode}</strong></td>
                    <td>{r.name}</td>
                    <td><span className="badge">{r.triggerEvent}</span></td>
                    <td>{r.executionCount}</td>
                    <td>
                      <button
                        className="btn-outline"
                        disabled={busy}
                        onClick={() => execute(() => enterpriseApi.executeAutomationRule(r.id), `Triggered ${r.ruleCode}`)}
                      >
                        Test Run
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
