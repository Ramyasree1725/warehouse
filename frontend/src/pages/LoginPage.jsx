import { Boxes, ShieldCheck } from 'lucide-react';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { api } from '../services/api';

const DEMO_ACCOUNTS = [
  { label: 'Super Admin', email: 'superadmin@wms.demo', role: 'SUPER_ADMIN' },
  { label: 'Warehouse Manager', email: 'whmanager@wms.demo', role: 'WAREHOUSE_MANAGER' },
  { label: 'Inventory Manager', email: 'inventory@wms.demo', role: 'INVENTORY_MANAGER' },
  { label: 'Warehouse Staff', email: 'staff@wms.demo', role: 'WAREHOUSE_STAFF' },
  { label: 'Procurement Mgr', email: 'procurement@wms.demo', role: 'PROCUREMENT_MANAGER' },
  { label: 'Sales Manager', email: 'sales@wms.demo', role: 'SALES_MANAGER' },
];

export function LoginPage() {
  const [email, setEmail] = useState('superadmin@wms.demo');
  const [password, setPassword] = useState('Wms@1234');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const { loginSession } = useAuth();
  const navigate = useNavigate();

  const submitLogin = async (loginEmail, loginPass) => {
    setError('');
    setLoading(true);
    try {
      const res = await api.post('/auth/login', { email: loginEmail, password: loginPass });
      const { accessToken, user } = res.data.data;
      loginSession(accessToken, user);
      navigate('/workspace');
    } catch (err) {
      setError(err?.response?.data?.message || 'Login failed. Verify Spring Boot backend on port 8097.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 24 }}>
      <div style={{ maxWidth: 960, width: '100%', display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', gap: 28, alignItems: 'center' }}>
        <div>
          <div style={{ display: 'inline-flex', alignItems: 'center', gap: 8, background: '#172554', border: '1px solid #1d4ed8', color: '#93c5fd', padding: '5px 12px', borderRadius: 999, fontSize: 12, fontWeight: 600 }}>
            <Boxes size={15} /> JAVA 21 • SPRING BOOT 3 • MYSQL 8 SCHEMA
          </div>
          <h1 style={{ fontSize: 36, lineHeight: 1.15, marginTop: 16, color: '#fff' }}>
            Enterprise Warehouse &amp; Supply Chain ERP
          </h1>
          <p style={{ color: '#94a3b8', fontSize: 14.5, lineHeight: 1.6 }}>
            Manage multi-warehouse storage bins, optimistic-locked inventory ledgers, partial GRNs,
            inter-warehouse stock transfers, customer sales reservations, picking, packing, shipments, and audit trails.
          </p>
        </div>

        <div className="panel" style={{ padding: 26 }}>
          <h2 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8, fontSize: 18 }}>
            <ShieldCheck size={20} color="#60a5fa" /> Sign In to WMS Portal
          </h2>
          {error && (
            <div style={{ background: '#450a0a', border: '1px solid #991b1b', color: '#fecaca', padding: '8px 12px', borderRadius: 8, fontSize: 12.5, marginBottom: 12 }}>
              {error}
            </div>
          )}

          <form
            onSubmit={(e) => {
              e.preventDefault();
              submitLogin(email, password);
            }}
            style={{ display: 'flex', flexDirection: 'column', gap: 12 }}
          >
            <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Email" />
            <input type="password" required value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Password" />
            <button disabled={loading} type="submit" className="btn-primary" style={{ padding: 11 }}>
              {loading ? 'Signing In...' : 'Access Enterprise WMS'}
            </button>
          </form>

          <div style={{ marginTop: 20, borderTop: '1px solid #1e293b', paddingTop: 14 }}>
            <div style={{ fontSize: 11, color: '#94a3b8', fontWeight: 700, marginBottom: 10 }}>
              1-CLICK DEMO ROLE CREDENTIALS (All 6 Roles)
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
              {DEMO_ACCOUNTS.map((acc) => (
                <button
                  key={acc.email}
                  type="button"
                  disabled={loading}
                  onClick={() => {
                    setEmail(acc.email);
                    setPassword('Wms@1234');
                    submitLogin(acc.email, 'Wms@1234');
                  }}
                  className="btn-outline"
                  style={{ textAlign: 'left', padding: '7px 10px' }}
                >
                  <div style={{ fontWeight: 600, color: '#f8fafc' }}>{acc.label}</div>
                  <div style={{ fontSize: 10, color: '#94a3b8' }}>{acc.email}</div>
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
