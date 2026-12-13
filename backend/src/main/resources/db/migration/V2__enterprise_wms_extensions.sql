-- ENTERPRISE WMS RELATIONAL MYSQL 8 EXTENSIONS (22 ADDITIONAL TABLES)

CREATE TABLE IF NOT EXISTS cycle_count_plans (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  plan_code VARCHAR(60) NOT NULL UNIQUE,
  warehouse_id BIGINT NOT NULL,
  zone_code VARCHAR(50),
  scheduled_date DATE NOT NULL,
  status VARCHAR(30) NOT NULL,
  assigned_counter VARCHAR(150),
  blind_count BOOLEAN NOT NULL DEFAULT TRUE,
  total_variance_units INT NOT NULL DEFAULT 0,
  total_variance_value DECIMAL(14,2) NOT NULL DEFAULT 0.00,
  notes VARCHAR(400),
  created_by VARCHAR(150),
  approved_by VARCHAR(150),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  reconciled_at TIMESTAMP NULL,
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id)
);

CREATE TABLE IF NOT EXISTS cycle_count_lines (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  plan_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  sku VARCHAR(60) NOT NULL,
  bin_code VARCHAR(80),
  expected_qty INT NOT NULL DEFAULT 0,
  counted_qty INT,
  variance_qty INT NOT NULL DEFAULT 0,
  unit_cost DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  variance_value DECIMAL(14,2) NOT NULL DEFAULT 0.00,
  recount_required BOOLEAN NOT NULL DEFAULT FALSE,
  counted_by VARCHAR(150),
  counted_at TIMESTAMP NULL,
  discrepancy_reason VARCHAR(255),
  FOREIGN KEY (plan_id) REFERENCES cycle_count_plans(id),
  FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS pick_waves (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  wave_code VARCHAR(60) NOT NULL UNIQUE,
  warehouse_id BIGINT NOT NULL,
  status VARCHAR(30) NOT NULL,
  priority_level VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
  assigned_picker VARCHAR(150),
  total_orders INT NOT NULL DEFAULT 0,
  total_units INT NOT NULL DEFAULT 0,
  picked_units INT NOT NULL DEFAULT 0,
  created_by VARCHAR(150),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  released_at TIMESTAMP NULL,
  completed_at TIMESTAMP NULL,
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id)
);

CREATE TABLE IF NOT EXISTS pick_wave_lines (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  wave_id BIGINT NOT NULL,
  sales_order_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  sku VARCHAR(60) NOT NULL,
  bin_code VARCHAR(80),
  requested_qty INT NOT NULL,
  picked_qty INT NOT NULL DEFAULT 0,
  completed BOOLEAN NOT NULL DEFAULT FALSE,
  FOREIGN KEY (wave_id) REFERENCES pick_waves(id),
  FOREIGN KEY (sales_order_id) REFERENCES sales_orders(id),
  FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS putaway_tasks (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  task_code VARCHAR(60) NOT NULL UNIQUE,
  warehouse_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  target_bin_id BIGINT,
  target_bin_code VARCHAR(80),
  quantity INT NOT NULL,
  source_reference VARCHAR(80),
  status VARCHAR(30) NOT NULL,
  assigned_to VARCHAR(150),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  completed_at TIMESTAMP NULL,
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id),
  FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS dock_doors (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  warehouse_id BIGINT NOT NULL,
  door_code VARCHAR(40) NOT NULL UNIQUE,
  door_type VARCHAR(30) NOT NULL DEFAULT 'BOTH',
  supports_reefer BOOLEAN NOT NULL DEFAULT FALSE,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id)
);

CREATE TABLE IF NOT EXISTS dock_appointments (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  appointment_code VARCHAR(60) NOT NULL UNIQUE,
  dock_door_id BIGINT NOT NULL,
  warehouse_id BIGINT NOT NULL,
  direction VARCHAR(20) NOT NULL,
  carrier_name VARCHAR(120) NOT NULL,
  trailer_number VARCHAR(60),
  driver_name VARCHAR(120),
  reference_number VARCHAR(80),
  window_start TIMESTAMP NOT NULL,
  window_end TIMESTAMP NOT NULL,
  status VARCHAR(30) NOT NULL,
  checked_in_at TIMESTAMP NULL,
  completed_at TIMESTAMP NULL,
  created_by VARCHAR(150),
  FOREIGN KEY (dock_door_id) REFERENCES dock_doors(id),
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id)
);

CREATE TABLE IF NOT EXISTS carrier_manifests (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  manifest_number VARCHAR(60) NOT NULL UNIQUE,
  warehouse_id BIGINT NOT NULL,
  carrier_name VARCHAR(120) NOT NULL,
  vehicle_number VARCHAR(60),
  shipment_count INT NOT NULL DEFAULT 0,
  total_weight_kg DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  status VARCHAR(30) NOT NULL,
  dispatched_by VARCHAR(150),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  dispatched_at TIMESTAMP NULL,
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id)
);

CREATE TABLE IF NOT EXISTS reorder_policies (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  warehouse_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  safety_stock INT NOT NULL DEFAULT 10,
  reorder_point INT NOT NULL DEFAULT 20,
  max_stock_level INT NOT NULL DEFAULT 200,
  lead_time_days INT NOT NULL DEFAULT 5,
  avg_daily_demand DECIMAL(10,2) NOT NULL DEFAULT 3.00,
  preferred_supplier_id BIGINT,
  auto_replenish BOOLEAN NOT NULL DEFAULT FALSE,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_reorder_wh_prod (warehouse_id, product_id),
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id),
  FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS quality_holds (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  hold_code VARCHAR(60) NOT NULL UNIQUE,
  warehouse_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  batch_number VARCHAR(80),
  quantity INT NOT NULL,
  status VARCHAR(30) NOT NULL,
  reason VARCHAR(255) NOT NULL,
  inspector_notes VARCHAR(400),
  created_by VARCHAR(150),
  resolved_by VARCHAR(150),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  resolved_at TIMESTAMP NULL,
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id),
  FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS operational_alerts (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  alert_code VARCHAR(80) NOT NULL UNIQUE,
  category VARCHAR(30) NOT NULL,
  severity VARCHAR(20) NOT NULL,
  warehouse_id BIGINT,
  product_id BIGINT,
  title VARCHAR(180) NOT NULL,
  message VARCHAR(500) NOT NULL,
  acknowledged BOOLEAN NOT NULL DEFAULT FALSE,
  resolved BOOLEAN NOT NULL DEFAULT FALSE,
  acknowledged_by VARCHAR(150),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  resolved_at TIMESTAMP NULL
);

CREATE TABLE IF NOT EXISTS supplier_scorecards (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  supplier_id BIGINT NOT NULL UNIQUE,
  supplier_name VARCHAR(150) NOT NULL,
  total_orders INT NOT NULL DEFAULT 0,
  on_time_rate DECIMAL(5,2) NOT NULL DEFAULT 95.00,
  quality_acceptance_rate DECIMAL(5,2) NOT NULL DEFAULT 98.00,
  fill_rate DECIMAL(5,2) NOT NULL DEFAULT 96.00,
  composite_score DECIMAL(5,2) NOT NULL DEFAULT 96.30,
  tier VARCHAR(20) NOT NULL DEFAULT 'GOLD',
  evaluated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (supplier_id) REFERENCES suppliers(id)
);

CREATE TABLE IF NOT EXISTS storage_fee_policies (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  warehouse_id BIGINT NOT NULL UNIQUE,
  daily_unit_rate DECIMAL(10,4) NOT NULL DEFAULT 0.5000,
  inbound_handling_fee DECIMAL(10,2) NOT NULL DEFAULT 2.00,
  outbound_pick_fee DECIMAL(10,2) NOT NULL DEFAULT 3.00,
  tax_rate_percent DECIMAL(5,2) NOT NULL DEFAULT 18.00,
  currency_code VARCHAR(10) NOT NULL DEFAULT 'INR',
  updated_by VARCHAR(150),
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id)
);

CREATE TABLE IF NOT EXISTS warehouse_invoices (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  invoice_number VARCHAR(60) NOT NULL UNIQUE,
  warehouse_id BIGINT NOT NULL,
  period_start DATE NOT NULL,
  period_end DATE NOT NULL,
  billable_units BIGINT NOT NULL DEFAULT 0,
  storage_subtotal DECIMAL(14,2) NOT NULL DEFAULT 0.00,
  handling_subtotal DECIMAL(14,2) NOT NULL DEFAULT 0.00,
  tax_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
  total_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
  status VARCHAR(30) NOT NULL,
  generated_by VARCHAR(150),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  paid_at TIMESTAMP NULL,
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id)
);

CREATE TABLE IF NOT EXISTS billing_line_items (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  invoice_id BIGINT NOT NULL,
  charge_type VARCHAR(40) NOT NULL,
  description VARCHAR(255) NOT NULL,
  quantity BIGINT NOT NULL,
  unit_rate DECIMAL(10,4) NOT NULL,
  line_total DECIMAL(14,2) NOT NULL,
  FOREIGN KEY (invoice_id) REFERENCES warehouse_invoices(id)
);

CREATE TABLE IF NOT EXISTS labor_shift_logs (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  shift_code VARCHAR(60) NOT NULL UNIQUE,
  warehouse_id BIGINT NOT NULL,
  staff_email VARCHAR(150) NOT NULL,
  shift_date DATE NOT NULL,
  task_area VARCHAR(40) NOT NULL,
  hours_worked DECIMAL(5,2) NOT NULL,
  units_processed INT NOT NULL,
  units_per_hour DECIMAL(8,2) NOT NULL,
  error_count INT NOT NULL DEFAULT 0,
  logged_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id)
);

CREATE TABLE IF NOT EXISTS shipment_tracking_events (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tracking_number VARCHAR(80) NOT NULL,
  sales_order_id BIGINT,
  milestone VARCHAR(50) NOT NULL,
  facility_location VARCHAR(150) NOT NULL,
  remarks VARCHAR(300),
  recorded_by VARCHAR(150),
  occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS compliance_audit_checklists (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  checklist_code VARCHAR(60) NOT NULL UNIQUE,
  warehouse_id BIGINT NOT NULL,
  audit_domain VARCHAR(60) NOT NULL,
  title VARCHAR(180) NOT NULL,
  score_percent INT NOT NULL DEFAULT 100,
  passed BOOLEAN NOT NULL DEFAULT TRUE,
  findings VARCHAR(500),
  auditor_email VARCHAR(150),
  audited_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id)
);

CREATE TABLE IF NOT EXISTS automation_rules (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  rule_code VARCHAR(60) NOT NULL UNIQUE,
  name VARCHAR(150) NOT NULL,
  trigger_event VARCHAR(60) NOT NULL,
  condition_expr VARCHAR(255) NOT NULL,
  action_type VARCHAR(60) NOT NULL,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  execution_count BIGINT NOT NULL DEFAULT 0,
  updated_by VARCHAR(150),
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS lot_traceability_records (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  lot_number VARCHAR(80) NOT NULL UNIQUE,
  warehouse_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  supplier_id BIGINT,
  manufactured_date DATE,
  expiry_date DATE,
  received_qty INT NOT NULL,
  remaining_qty INT NOT NULL,
  status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (warehouse_id) REFERENCES warehouses(id),
  FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS serial_number_units (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  serial_number VARCHAR(100) NOT NULL UNIQUE,
  lot_number VARCHAR(80) NOT NULL,
  warehouse_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  state VARCHAR(30) NOT NULL DEFAULT 'IN_STOCK',
  assigned_order_id BIGINT,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS recall_notices (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  recall_code VARCHAR(60) NOT NULL UNIQUE,
  lot_number VARCHAR(80) NOT NULL,
  product_id BIGINT NOT NULL,
  severity VARCHAR(30) NOT NULL,
  reason VARCHAR(300) NOT NULL,
  affected_units INT NOT NULL DEFAULT 0,
  status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
  issued_by VARCHAR(150),
  issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
