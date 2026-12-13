# Enterprise Warehouse Management System (WMS)

Full-stack Enterprise WMS built with **Java 21 + Spring Boot 3.4.3 + Spring Security + JWT + Spring Data JPA + MySQL 8 Schema** and **React.js + Vite + Recharts + Axios**.

## Key Enterprise Features
- **6 Role-Based Access Accounts (`BCrypt` + Spring Security `@PreAuthorize`):** `SUPER_ADMIN`, `WAREHOUSE_MANAGER`, `INVENTORY_MANAGER`, `WAREHOUSE_STAFF`, `PROCUREMENT_MANAGER`, `SALES_MANAGER`
- **29 Relational Tables (`V1__init_wms_schema.sql`):** Warehouses -> Zones -> Aisles -> Racks -> Bins, Categories, Products, Suppliers, Customers, Optimistic-Locked Inventory, Movements, Purchase Orders, Goods Receipts, Stock Transfers, Sales Orders, Stock Reservations, Picking, Packing, Shipments, Returns, and Audit Logs
- **Business Rules Enforced:** Unique SKU & Barcode (`409`), Negative/under-reserved inventory prevention (`400`), Historical product deletion protection (`409`), Partial PO receiving & GRN batch logging, Stock Transfer availability checks, Sales Order reservations & cancellation release, CSV inventory valuation export
- **Rich Development Seed Data:** 3 warehouses, 10 zones, 30 bins, 20 categories, 100 products, 10 suppliers, 20 customers, sample POs/GRNs/Sales Orders
- **Swagger / OpenAPI:** `http://localhost:8097/swagger-ui.html`

## Quick Start
1. Backend (`http://localhost:8097`):
   - `cd backend`
   - Run with Maven (`mvn spring-boot:run`) — uses zero-config embedded MySQL-mode H2 by default, or pass MySQL 8 `DB_URL=jdbc:mysql://localhost:3306/wms_db`, `DB_DRIVER=com.mysql.cj.jdbc.Driver`, `DB_USER`, `DB_PASS`
2. Frontend (`http://localhost:5185`):
   - `cd frontend && npm install && npm run dev`

## Seeded Demo Credentials (Password: `Wms@1234` for all roles)
- **Super Admin:** `superadmin@wms.demo`
- **Warehouse Manager:** `whmanager@wms.demo`
- **Inventory Manager:** `inventory@wms.demo`
- **Warehouse Staff:** `staff@wms.demo`
- **Procurement Manager:** `procurement@wms.demo`
- **Sales Manager:** `sales@wms.demo`
