-- ============================================================================
-- Enterprise WMS Extended Analytics Views & Performance Indexes (MySQL 8+)
-- Covers Cross-Docking, Cold-Chain Telemetry, Slotting Optimization,
-- Cartonization & Freight Rating, RMA Inspection, and Kitting/VAS Modules.
-- ============================================================================

-- 1. Cross-Docking SLA & Staging Lane Utilization View
CREATE OR REPLACE VIEW vw_cross_dock_sla_summary AS
SELECT
    o.warehouse_id,
    COUNT(*) AS total_orders,
    SUM(CASE WHEN o.status IN ('DISPATCHED', 'PARTIALLY_COMPLETED') THEN 1 ELSE 0 END) AS completed_orders,
    SUM(CASE WHEN o.status = 'ON_HOLD' THEN 1 ELSE 0 END) AS exception_hold_orders,
    SUM(CASE WHEN o.dispatched_at IS NOT NULL AND o.dispatched_at <= o.target_dispatch_at THEN 1 ELSE 0 END) AS on_time_dispatches,
    ROUND(
        AVG(
            CASE
                WHEN o.actual_arrival_at IS NOT NULL AND o.dispatched_at IS NOT NULL
                THEN TIMESTAMPDIFF(MINUTE, o.actual_arrival_at, o.dispatched_at)
                ELSE NULL
            END
        ),
        1
    ) AS avg_turnaround_minutes,
    SUM(o.total_pallets) AS total_pallets_processed,
    SUM(o.total_weight_kg) AS total_weight_kg_processed
FROM cd_orders o
GROUP BY o.warehouse_id;

CREATE OR REPLACE VIEW vw_staging_lane_utilization AS
SELECT
    l.id AS lane_id,
    l.warehouse_id,
    l.lane_code,
    l.zone_code,
    l.lane_type,
    l.status,
    l.occupied_pallets,
    l.max_pallet_capacity,
    ROUND((l.occupied_pallets * 100.0) / NULLIF(l.max_pallet_capacity, 0), 2) AS pallet_utilization_pct,
    l.current_weight_kg,
    l.max_weight_kg,
    ROUND((l.current_weight_kg * 100.0) / NULLIF(l.max_weight_kg, 0), 2) AS weight_utilization_pct,
    l.supports_cold_chain
FROM cd_staging_lanes l;

-- 2. Cold-Chain Compliance & Hazmat Capacity Views
CREATE OR REPLACE VIEW vw_cold_chain_zone_compliance AS
SELECT
    z.id AS zone_rule_id,
    z.warehouse_id,
    z.zone_code,
    z.thermal_band,
    z.min_temp_celsius,
    z.max_temp_celsius,
    COUNT(r.id) AS total_readings,
    SUM(CASE WHEN r.within_threshold = TRUE THEN 1 ELSE 0 END) AS compliant_readings,
    SUM(CASE WHEN r.within_threshold = FALSE THEN 1 ELSE 0 END) AS breach_readings,
    ROUND(
        (SUM(CASE WHEN r.within_threshold = TRUE THEN 1 ELSE 0 END) * 100.0) / NULLIF(COUNT(r.id), 0),
        2
    ) AS compliance_pct,
    ROUND(MIN(r.temperature_celsius), 2) AS min_observed_c,
    ROUND(MAX(r.temperature_celsius), 2) AS max_observed_c,
    ROUND(AVG(r.temperature_celsius), 2) AS avg_observed_c
FROM cc_zone_rules z
LEFT JOIN cc_sensor_readings r ON r.zone_rule_id = z.id
GROUP BY
    z.id,
    z.warehouse_id,
    z.zone_code,
    z.thermal_band,
    z.min_temp_celsius,
    z.max_temp_celsius;

CREATE OR REPLACE VIEW vw_hazmat_permit_headroom AS
SELECT
    p.id AS permit_id,
    p.warehouse_id,
    p.zone_code,
    p.permit_number,
    p.hazmat_class,
    p.un_number,
    p.current_stored_kg,
    p.max_authorized_kg,
    (p.max_authorized_kg - p.current_stored_kg) AS remaining_capacity_kg,
    ROUND((p.current_stored_kg * 100.0) / NULLIF(p.max_authorized_kg, 0), 2) AS capacity_used_pct,
    p.valid_until,
    p.compliance_state
FROM cc_hazmat_permits p;

-- 3. Slotting ABC-XYZ Velocity & Walk-Savings Views
CREATE OR REPLACE VIEW vw_slotting_abc_xyz_summary AS
SELECT
    sp.warehouse_id,
    sp.abc_class,
    sp.xyz_class,
    COUNT(*) AS sku_count,
    ROUND(SUM(sp.daily_pick_hits), 2) AS total_daily_pick_hits,
    ROUND(AVG(sp.unit_weight_kg), 3) AS avg_unit_weight_kg
FROM sl_sku_profiles sp
GROUP BY sp.warehouse_id, sp.abc_class, sp.xyz_class;

CREATE OR REPLACE VIEW vw_slotting_savings_pipeline AS
SELECT
    r.warehouse_id,
    r.status,
    COUNT(*) AS recommendation_count,
    ROUND(SUM(r.estimated_daily_meters_saved), 2) AS total_daily_meters_saved,
    ROUND(AVG(r.ergonomic_score_gain), 2) AS avg_ergonomic_score_gain
FROM sl_recommendations r
GROUP BY r.warehouse_id, r.status;

-- 4. Cartonization Fill Efficiency & Carrier Spend Views
CREATE OR REPLACE VIEW vw_cartonization_efficiency AS
SELECT
    p.warehouse_id,
    COUNT(*) AS total_plans,
    SUM(p.total_units) AS total_units_packed,
    SUM(p.total_boxes) AS total_boxes_used,
    ROUND(AVG(p.average_fill_pct), 2) AS mean_volume_fill_pct,
    ROUND(SUM(p.total_gross_weight_kg), 3) AS sum_gross_weight_kg,
    ROUND(SUM(p.billable_weight_kg), 3) AS sum_billable_weight_kg,
    ROUND(SUM(p.packaging_material_cost_inr), 2) AS total_packaging_cost_inr
FROM fp_cartonization_plans p
GROUP BY p.warehouse_id;

CREATE OR REPLACE VIEW vw_freight_carrier_selection_stats AS
SELECT
    q.carrier_name,
    q.service_tier,
    COUNT(*) AS total_quotes_generated,
    SUM(CASE WHEN q.status IN ('SELECTED', 'BOOKED') THEN 1 ELSE 0 END) AS times_awarded,
    ROUND(AVG(q.total_freight_inr), 2) AS avg_quoted_freight_inr,
    ROUND(AVG(q.estimated_transit_days), 1) AS avg_transit_days
FROM fp_freight_quotes q
GROUP BY q.carrier_name, q.service_tier;

-- 5. Reverse Logistics RMA Recovery & Kitting Output Views
CREATE OR REPLACE VIEW vw_rma_recovery_performance AS
SELECT
    o.warehouse_id,
    COUNT(DISTINCT o.id) AS total_rma_orders,
    SUM(o.total_units_expected) AS units_returned,
    SUM(o.total_units_inspected) AS units_inspected,
    ROUND(SUM(o.total_recovery_value_inr), 2) AS gross_recovery_value_inr
FROM rma_inspection_orders o
GROUP BY o.warehouse_id;

CREATE OR REPLACE VIEW vw_kitting_vas_revenue_summary AS
SELECT
    t.warehouse_id,
    t.service_type,
    COUNT(*) AS task_count,
    SUM(t.units_to_process) AS total_units_processed,
    ROUND(SUM(CASE WHEN t.status = 'COMPLETED' THEN t.total_fee_inr ELSE 0 END), 2) AS realized_revenue_inr,
    ROUND(SUM(CASE WHEN t.status IN ('QUEUED', 'IN_PROGRESS') THEN t.total_fee_inr ELSE 0 END), 2) AS pipeline_revenue_inr
FROM kit_vas_tasks t
GROUP BY t.warehouse_id, t.service_type;

-- 6. Supporting Analytical Indexes
CREATE INDEX idx_cd_orders_wh_status ON cd_orders (warehouse_id, status);
CREATE INDEX idx_cc_readings_zone_time ON cc_sensor_readings (zone_rule_id, recorded_at);
CREATE INDEX idx_sl_recs_wh_status ON sl_recommendations (warehouse_id, status);
CREATE INDEX idx_fp_quotes_plan_total ON fp_freight_quotes (plan_id, total_freight_inr);
CREATE INDEX idx_rma_items_order_disp ON rma_inspection_items (rma_order_id, disposition);
CREATE INDEX idx_kit_wo_wh_status ON kit_work_orders (warehouse_id, status);
