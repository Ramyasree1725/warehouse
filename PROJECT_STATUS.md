# Enterprise WMS — Development & Verification Tracker

- Phase 1-3: 29-table MySQL relational schema (`V1__init_wms_schema.sql`), JWT RBAC (6 roles), 3 Warehouses, 10 Zones, 30 Bins, 20 Categories, 100 Products, 10 Suppliers, 20 Customers — DONE
- Phase 4-7: Transactional Inventory Ledger, Partial GRN, Inter-Warehouse Stock Transfers, Sales Reservations, Picking/Packing/Shipping, Returns, Reports & Audit Logs — DONE
- Phase 8-9: Complete React.js ERP UI + Spring Boot `WmsIntegrationTest` (`mvn test`: 1/1 passing) + Vitest (`npm test`: 1/1 passing) + Vite production build (`npm run build` clean) + LOC count (`45` files, `3,838` total lines / `3,440` non-empty lines via `node scripts/count-loc.mjs`) — DONE
