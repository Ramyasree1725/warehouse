# WMS Database ER Diagram

```mermaid
erDiagram
  users ||--o{ user_roles : has
  roles ||--o{ user_roles : assigned
  warehouses ||--o{ warehouse_zones : contains
  warehouse_zones ||--o{ warehouse_aisles : contains
  warehouse_aisles ||--o{ warehouse_racks : contains
  warehouse_racks ||--o{ warehouse_bins : contains
  categories ||--o{ products : classifies
  warehouses ||--o{ inventory : holds
  products ||--o{ inventory : stocked_in
  suppliers ||--o{ purchase_orders : supplies
  purchase_orders ||--o{ purchase_order_items : contains
  purchase_orders ||--o{ goods_receipts : receives
  customers ||--o{ sales_orders : places
  sales_orders ||--o{ sales_order_items : contains
  sales_orders ||--o{ stock_reservations : reserves
  sales_orders ||--o{ picking_tasks : schedules
  sales_orders ||--o{ packing_records : packs
  sales_orders ||--o{ shipments : dispatches
```
