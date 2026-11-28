# Architecture diagrams

## Layered architecture
```mermaid
flowchart TD
 UI[HTML CSS JavaScript] <-->|HTTP JSON| C[REST Controllers]
 C --> S[Service Layer]
 S --> A[CLook LOOK SCAN and Capacity Validation]
 S --> R[Repository via JdbcTemplate]
 R <-->|SQL transactions| DB[(MySQL)]
```

## Order fulfillment flow
```mermaid
flowchart TD
 A[Customer creates order] --> B[Validate customer product and stock]
 B --> C[Save order and order items]
 C --> D[Load pending picking lines]
 D --> E[Build capacity constrained batch]
 E --> F[Schedule unique storage tiers]
 F --> G[Simulate lift and pick items]
 G --> H[Return to Floor 0]
 H --> I[Update inventory and picking logs]
 I --> J[Update order status and trip history]
 J --> K[Refresh analytics dashboard]
```

## ER diagram
```mermaid
erDiagram
 CUSTOMERS ||--o{ ORDERS : places
 ORDERS ||--|{ ORDER_ITEMS : contains
 PRODUCTS ||--o{ ORDER_ITEMS : requested
 WAREHOUSE_TIERS ||--o{ STORAGE_BINS : contains
 STORAGE_BINS ||--o{ INVENTORY : stores
 PRODUCTS ||--o{ INVENTORY : stocked_as
 LIFT_TRIPS ||--o{ PICKING_LOGS : records
 ORDER_ITEMS ||--o{ PICKING_LOGS : fulfilled_by
 STORAGE_BINS ||--o{ PICKING_LOGS : picked_from
```
