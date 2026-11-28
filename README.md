# AS/RS Automated Warehouse Order-Picking Lift Simulation

A Java 17 + Spring Boot + MySQL + HTML/CSS/JavaScript academic project. It simulates a single warehouse lift serving 20 storage tiers and a Floor 0 packing station.

> Software simulation only. It does not control a physical lift, motor, PLC, sensor or other hardware.

## Features
- 20 storage tiers, multiple storage bins, products and inventory.
- Customer orders with multiple product lines through REST API.
- Greedy batch formation with 100 kg and 10-unit trip limits.
- C-LOOK primary scheduler; LOOK and SCAN alternatives.
- Unique tier visits and explicit physical return to Floor 0.
- Inventory decrement, order progress, trip history and picking logs.
- Transactional order creation and trip fulfillment.
- Browser dashboard with warehouse tiers, lift animation and analytics.

## Requirements
- JDK 17+
- MySQL 8.0
- Maven 3.8+
- Optional: IntelliJ IDEA/Eclipse and Postman

## Database setup
Run from the project root:
```bash
mysql -u root -p < database/schema.sql
mysql -u root -p asrs_warehouse < database/sample_data.sql
```
Default local credentials in `application.properties` are root/root. Prefer environment variables for your own password:
```bash
# macOS/Linux
export DB_USERNAME=root
export DB_PASSWORD=your_password
# Windows PowerShell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_password"
```

## Run
```bash
mvn clean test
mvn spring-boot:run
```
Open http://localhost:8080. Health check: http://localhost:8080/api/health.

## Demo
1. Load the schema and sample data.
2. Start the application.
3. Inspect the sample orders and inventory.
4. Click **Run lift simulation**.
5. Watch the lift visit the requested floors and return to Floor 0.
6. Review updated stock, order statuses and trip history.
7. Create another order and run again.

## REST API
Base URL `http://localhost:8080/api`.

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/health` | Health check |
| GET | `/warehouse/tiers` | Warehouse tiers |
| GET | `/inventory` | Inventory |
| GET | `/orders` | Orders |
| POST | `/orders` | Create order |
| POST | `/lift/process?algorithm=C-LOOK` | Process pending orders |
| POST | `/lift/process?algorithm=LOOK` | Run LOOK |
| POST | `/lift/process?algorithm=SCAN` | Run SCAN |
| GET | `/lift/trips` | Trip history |
| GET | `/lift/picking-logs` | Picking audit |
| GET | `/analytics` | Dashboard metrics |

Create-order JSON:
```json
{
  "customerId": 1,
  "items": [
    {"productId": 1, "quantity": 2},
    {"productId": 3, "quantity": 1}
  ]
}
```

## Algorithm explanation
C-LOOK sorts unique requested tiers. From the current floor, it services requests at or above the head in ascending order, then wraps to lower requests in ascending order. The scheduler returns the service order only; the warehouse trip layer adds the physical return to Floor 0.

For requests `[3,5,12,18]`, depot-start physical route is:
`0 -> 3 -> 5 -> 12 -> 18 -> 0`
Distance = `3 + 2 + 7 + 6 + 18 = 36 floor units`.

A physical lift cannot perform a zero-cost circular jump. For a lift starting at Floor 0 with all requested tiers above it, C-LOOK and LOOK produce the same ascending service sequence. Do not claim a performance advantage in this configuration. At an intermediate starting position with requests on both sides, the scheduling orders differ.

Complexity for `n` requests: `O(n log n)` time due to sorting/tree insertion and `O(n)` additional space.

## Database tables
`customers`, `warehouse_tiers`, `storage_bins`, `products`, `inventory`, `orders`, `order_items`, `lift_trips`, `picking_logs`.

Key relationships: customers→orders→order_items; products→order_items; tiers→bins→inventory; products→inventory; trips→picking_logs; order_items→picking_logs.

## Architecture
Browser UI → REST Controller → Service Layer → Scheduler / Capacity Logic → JdbcTemplate DAO → MySQL.
See `docs/architecture.md` for Mermaid diagrams.

## Important simplifications to explain honestly
- Demo inventory places each sample product in one bin. The schema supports multiple product/bin records, but this service selects the first available matching bin.
- Batching uses a simple FIFO greedy strategy, not an optimal bin-packing solver.
- Capacity values are constants in the service for readability.
- The lift starts and ends at Floor 0; there is one lift and one active processing flow.
- The demo marks outstanding orders ON_HOLD if no remaining stock can be picked. A production implementation should track shortages at individual order-item level and support replenishment/backorders.
- Dashboard animation visualizes backend results; it is not real-time hardware control.
- Orders-per-hour is not reported because no controlled simulation clock is implemented.
- SCAN's physical-end behaviour and C-LOOK's circular wrap are most meaningfully distinguished with an intermediate starting position. The actual warehouse process always returns to Floor 0 after each trip.

## CDAC interview project summary
"This project simulates an Automated Storage and Retrieval System for a warehouse with 20 storage tiers and a Floor 0 packing station. Customer orders are converted into picking requests and grouped into trips subject to weight and unit capacity. The backend applies C-LOOK scheduling to order unique storage tiers, simulates the lift collecting products and physically returning to Floor 0, and records inventory and order changes transactionally in MySQL. Spring Boot exposes REST APIs, while an HTML/CSS/JavaScript dashboard visualizes the warehouse, movement and performance. I also implemented LOOK and SCAN to compare scheduling behaviour and documented why a physical lift cannot treat the circular jump as zero-cost movement."

## Upload to GitHub
1. Sign in to GitHub and select **New repository**.
2. Name it `asrs-warehouse-lift-simulation`.
3. Choose Public or Private. Do not initialize another README.
4. Extract this ZIP.
5. Open a terminal inside the extracted `asrs-warehouse-lift` directory.
6. Run:
```bash
git init
git add .
git commit -m "Initial ASRS warehouse lift simulation"
git branch -M main
git remote add origin https://github.com/YOUR-USERNAME/asrs-warehouse-lift-simulation.git
git push -u origin main
```
Replace `YOUR-USERNAME` with your GitHub username. Authenticate when prompted. Alternatively use GitHub **Add file → Upload files**, though Git is better for version history.
