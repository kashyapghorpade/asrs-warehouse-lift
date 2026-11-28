
package com.cdac.asrs.service;

import com.cdac.asrs.dto.CreateOrderRequest;
import com.cdac.asrs.scheduling.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.*;
import java.util.*;

@Service
public class WarehouseService {

 private final JdbcTemplate jdbc;

 private static final int MAX_UNITS = 10;
 private static final BigDecimal MAX_WEIGHT = new BigDecimal("100.00");

 public WarehouseService(JdbcTemplate jdbc) {
  this.jdbc = jdbc;
 }

 public List<Map<String, Object>> tiers() {
  return jdbc.queryForList(
          "SELECT tier_id AS floor, tier_name FROM warehouse_tiers ORDER BY tier_id"
  );
 }

 // Fetch all products for the order creation dropdown
 public List<Map<String, Object>> products() {
  return jdbc.queryForList(
          "SELECT product_id, sku, product_name, unit_weight_kg " +
                  "FROM products ORDER BY product_name"
  );
 }

 public List<Map<String, Object>> inventory() {
  return jdbc.queryForList(
          "SELECT p.product_id, p.sku, p.product_name, p.unit_weight_kg, " +
                  "i.quantity, b.bin_code, b.tier_id AS floor " +
                  "FROM inventory i " +
                  "JOIN products p ON p.product_id = i.product_id " +
                  "JOIN storage_bins b ON b.bin_id = i.bin_id " +
                  "ORDER BY b.tier_id, p.product_name"
  );
 }

 public List<Map<String, Object>> orders() {
  return jdbc.queryForList(
          "SELECT o.order_id, o.order_number, o.status, o.created_at, " +
                  "o.fulfilled_at, c.customer_name, " +
                  "COALESCE(SUM(oi.requested_quantity), 0) requested_units, " +
                  "COALESCE(SUM(oi.picked_quantity), 0) picked_units " +
                  "FROM orders o " +
                  "JOIN customers c ON c.customer_id = o.customer_id " +
                  "LEFT JOIN order_items oi ON oi.order_id = o.order_id " +
                  "GROUP BY o.order_id, o.order_number, o.status, " +
                  "o.created_at, o.fulfilled_at, c.customer_name " +
                  "ORDER BY o.created_at DESC"
  );
 }

 @Transactional
 public Map<String, Object> createOrder(CreateOrderRequest req) {

  Integer customer = jdbc.queryForObject(
          "SELECT COUNT(*) FROM customers WHERE customer_id = ?",
          Integer.class,
          req.customerId()
  );

  if (customer == null || customer == 0) {
   throw new IllegalArgumentException("Customer does not exist");
  }

  String number = "ORD-" + System.currentTimeMillis();

  jdbc.update(
          "INSERT INTO orders(order_number, customer_id, status) VALUES(?, ?, 'PENDING')",
          number,
          req.customerId()
  );

  Long orderId = jdbc.queryForObject(
          "SELECT order_id FROM orders WHERE order_number = ?",
          Long.class,
          number
  );

  Set<Long> seen = new HashSet<>();

  for (var item : req.items()) {

   if (!seen.add(item.productId())) {
    throw new IllegalArgumentException(
            "Duplicate product line; combine quantities"
    );
   }

   Integer exists = jdbc.queryForObject(
           "SELECT COUNT(*) FROM products WHERE product_id = ?",
           Integer.class,
           item.productId()
   );

   if (exists == null || exists == 0) {
    throw new IllegalArgumentException(
            "Unknown product " + item.productId()
    );
   }

   Integer stock = jdbc.queryForObject(
           "SELECT COALESCE(SUM(quantity), 0) FROM inventory WHERE product_id = ?",
           Integer.class,
           item.productId()
   );

   if (stock == null || stock < item.quantity()) {
    throw new IllegalArgumentException(
            "Insufficient stock for product " + item.productId()
    );
   }

   jdbc.update(
           "INSERT INTO order_items(order_id, product_id, requested_quantity) VALUES(?, ?, ?)",
           orderId,
           item.productId(),
           item.quantity()
   );
  }

  return Map.of(
          "orderId", orderId,
          "orderNumber", number,
          "status", "PENDING"
  );
 }

 @Transactional
 public List<Map<String, Object>> process(String algorithm) {

  LiftScheduler scheduler = choose(algorithm);
  List<Map<String, Object>> result = new ArrayList<>();

  while (true) {

   List<Pick> pending = loadPending();

   if (pending.isEmpty()) {
    break;
   }

   List<Pick> batch = new ArrayList<>();
   int units = 0;
   BigDecimal weight = BigDecimal.ZERO;

   for (Pick p : pending) {

    int take = Math.min(p.requested - p.picked, p.stock);

    int weightLimit = MAX_WEIGHT
            .divide(p.unitWeight, 0, RoundingMode.FLOOR)
            .intValue();

    take = Math.min(take, weightLimit);
    take = Math.min(take, MAX_UNITS - units);

    if (take <= 0) {
     continue;
    }

    batch.add(p.withQty(take));
    units += take;

    weight = weight.add(
            p.unitWeight.multiply(BigDecimal.valueOf(take))
    );

    if (units == MAX_UNITS) {
     break;
    }
   }

   if (batch.isEmpty()) {
    jdbc.update(
            "UPDATE orders SET status = 'ON_HOLD' " +
                    "WHERE status IN ('PENDING', 'PROCESSING', 'PARTIALLY_FULFILLED')"
    );
    break;
   }

   List<Integer> floors = batch.stream()
           .map(p -> p.floor)
           .distinct()
           .sorted()
           .toList();

   List<Integer> route = scheduler.schedule(0, floors);

   List<Integer> physical = new ArrayList<>();
   physical.add(0);
   physical.addAll(route);
   physical.add(0);

   int distance = distance(physical);

   jdbc.update(
           "INSERT INTO lift_trips(algorithm, movement_sequence, total_movement, " +
                   "total_units, total_weight_kg, status, completed_at) " +
                   "VALUES(?, ?, ?, ?, ?, 'COMPLETED', CURRENT_TIMESTAMP)",
           scheduler.getName(),
           join(physical),
           distance,
           units,
           weight
   );

   Long tripId = jdbc.queryForObject(
           "SELECT LAST_INSERT_ID()",
           Long.class
   );

   for (Pick p : batch) {

    int changed = jdbc.update(
            "UPDATE inventory SET quantity = quantity - ? " +
                    "WHERE inventory_id = ? AND quantity >= ?",
            p.qty,
            p.inventoryId,
            p.qty
    );

    if (changed != 1) {
     throw new IllegalStateException(
             "Inventory changed during picking; transaction rolled back"
     );
    }

    jdbc.update(
            "UPDATE order_items SET picked_quantity = picked_quantity + ? " +
                    "WHERE order_item_id = ?",
            p.qty,
            p.itemId
    );

    jdbc.update(
            "INSERT INTO picking_logs(trip_id, order_item_id, bin_id, picked_quantity) " +
                    "VALUES(?, ?, ?, ?)",
            tripId,
            p.itemId,
            p.binId,
            p.qty
    );
   }

   jdbc.update(
           "UPDATE orders o SET status = CASE " +
                   "WHEN NOT EXISTS (SELECT 1 FROM order_items i " +
                   "WHERE i.order_id = o.order_id AND i.picked_quantity < i.requested_quantity) " +
                   "THEN 'FULFILLED' " +
                   "WHEN EXISTS (SELECT 1 FROM order_items i " +
                   "WHERE i.order_id = o.order_id AND i.picked_quantity > 0) " +
                   "THEN 'PARTIALLY_FULFILLED' ELSE 'PROCESSING' END, " +
                   "fulfilled_at = CASE " +
                   "WHEN NOT EXISTS (SELECT 1 FROM order_items i " +
                   "WHERE i.order_id = o.order_id AND i.picked_quantity < i.requested_quantity) " +
                   "THEN CURRENT_TIMESTAMP ELSE NULL END " +
                   "WHERE o.status <> 'ON_HOLD'"
   );

   result.add(Map.of(
           "tripId", tripId,
           "algorithm", scheduler.getName(),
           "route", physical,
           "movement", distance,
           "units", units,
           "weightKg", weight,
           "tiersVisited", floors
   ));
  }

  return result;
 }

 private List<Pick> loadPending() {

  return jdbc.query(
          "SELECT oi.order_item_id, oi.requested_quantity, oi.picked_quantity, " +
                  "p.unit_weight_kg, i.inventory_id, i.quantity stock, " +
                  "b.bin_id, b.tier_id " +
                  "FROM order_items oi " +
                  "JOIN orders o ON o.order_id = oi.order_id " +
                  "JOIN products p ON p.product_id = oi.product_id " +
                  "JOIN inventory i ON i.product_id = p.product_id AND i.quantity > 0 " +
                  "JOIN storage_bins b ON b.bin_id = i.bin_id " +
                  "WHERE oi.picked_quantity < oi.requested_quantity " +
                  "AND o.status IN ('PENDING', 'PROCESSING', 'PARTIALLY_FULFILLED') " +
                  "ORDER BY o.created_at, oi.order_item_id, b.tier_id",
          (rs, n) -> new Pick(
                  rs.getLong(1),
                  rs.getInt(2),
                  rs.getInt(3),
                  rs.getBigDecimal(4),
                  rs.getLong(5),
                  rs.getInt(6),
                  rs.getLong(7),
                  rs.getInt(8),
                  0
          )
  );
 }

 private LiftScheduler choose(String name) {

  if (name == null) {
   return new CLookScheduler();
  }

  return switch (name.toUpperCase(Locale.ROOT)) {
   case "LOOK" -> new LookScheduler();
   case "SCAN" -> new ScanScheduler();
   case "C-LOOK", "CLOOK", "C_LOOK" -> new CLookScheduler();
   default -> throw new IllegalArgumentException(
           "Use C-LOOK, LOOK or SCAN"
   );
  };
 }

 private int distance(List<Integer> r) {

  int d = 0;

  for (int i = 1; i < r.size(); i++) {
   d += Math.abs(r.get(i) - r.get(i - 1));
  }

  return d;
 }

 private String join(List<Integer> r) {
  return r.stream()
          .map(String::valueOf)
          .collect(java.util.stream.Collectors.joining(" -> "));
 }

 public List<Map<String, Object>> trips() {
  return jdbc.queryForList(
          "SELECT * FROM lift_trips ORDER BY trip_id DESC"
  );
 }

 public List<Map<String, Object>> logs() {
  return jdbc.queryForList(
          "SELECT pl.picking_log_id, lt.trip_id, o.order_number, " +
                  "p.product_name, pl.picked_quantity, b.bin_code, " +
                  "b.tier_id AS floor, pl.picked_at " +
                  "FROM picking_logs pl " +
                  "JOIN lift_trips lt ON lt.trip_id = pl.trip_id " +
                  "JOIN order_items oi ON oi.order_item_id = pl.order_item_id " +
                  "JOIN orders o ON o.order_id = oi.order_id " +
                  "JOIN products p ON p.product_id = oi.product_id " +
                  "JOIN storage_bins b ON b.bin_id = pl.bin_id " +
                  "ORDER BY pl.picking_log_id DESC"
  );
 }

 public Map<String, Object> analytics() {

  Map<String, Object> a = jdbc.queryForMap(
          "SELECT COUNT(*) totalOrders, " +
                  "COALESCE(SUM(status = 'FULFILLED'), 0) fulfilledOrders, " +
                  "COALESCE(SUM(status <> 'FULFILLED'), 0) pendingOrders " +
                  "FROM orders"
  );

  Map<String, Object> t = jdbc.queryForMap(
          "SELECT COUNT(*) trips, " +
                  "COALESCE(SUM(total_movement), 0) totalMovement, " +
                  "COALESCE(SUM(total_weight_kg), 0) totalWeight " +
                  "FROM lift_trips WHERE status = 'COMPLETED'"
  );

  Map<String, Object> tm = jdbc.queryForMap(
          "SELECT COALESCE(AVG(TIMESTAMPDIFF(SECOND, created_at, fulfilled_at))/60, 0) " +
                  "avgFulfillmentMinutes FROM orders WHERE fulfilled_at IS NOT NULL"
  );

  Map<String, Object> out = new LinkedHashMap<>();
  out.putAll(a);
  out.putAll(t);
  out.putAll(tm);

  double cap = ((Number) t.get("trips")).doubleValue()
          * MAX_WEIGHT.doubleValue();

  out.put(
          "weightUtilizationPercent",
          cap == 0 ? 0 : Math.round(
                  ((Number) t.get("totalWeight")).doubleValue() / cap * 10000.0
          ) / 100.0
  );

  out.put("maxLiftWeightKg", MAX_WEIGHT);
  out.put("maxUnitsPerTrip", MAX_UNITS);

  return out;
 }

 private record Pick(
         long itemId,
         int requested,
         int picked,
         BigDecimal unitWeight,
         long inventoryId,
         int stock,
         long binId,
         int floor,
         int qty
 ) {
  Pick withQty(int q) {
   return new Pick(
           itemId, requested, picked, unitWeight,
           inventoryId, stock, binId, floor, q
   );
  }
 }
}
