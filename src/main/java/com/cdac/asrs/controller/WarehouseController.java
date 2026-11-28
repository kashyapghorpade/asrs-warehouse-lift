
package com.cdac.asrs.controller;

import com.cdac.asrs.dto.CreateOrderRequest;
import com.cdac.asrs.service.WarehouseService;

import jakarta.validation.Valid;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class WarehouseController {

 private final WarehouseService service;

 public WarehouseController(WarehouseService service) {
  this.service = service;
 }

 @GetMapping("/health")
 public Map<String, String> health() {
  return Map.of("status", "UP");
 }

 @GetMapping("/warehouse/tiers")
 public List<Map<String, Object>> tiers() {
  return service.tiers();
 }

 // New endpoint to fetch products
 @GetMapping("/products")
 public List<Map<String, Object>> products() {
  return service.products();
 }

 @GetMapping("/inventory")
 public List<Map<String, Object>> inventory() {
  return service.inventory();
 }

 @GetMapping("/orders")
 public List<Map<String, Object>> orders() {
  return service.orders();
 }

 @PostMapping("/orders")
 public ResponseEntity<Map<String, Object>> create(
         @Valid @RequestBody CreateOrderRequest req
 ) {
  return ResponseEntity
          .status(HttpStatus.CREATED)
          .body(service.createOrder(req));
 }

 @PostMapping("/lift/process")
 public Map<String, Object> process(
         @RequestParam(defaultValue = "C-LOOK") String algorithm
 ) {
  List<Map<String, Object>> trips = service.process(algorithm);

  return Map.of(
          "algorithm", algorithm,
          "tripCount", trips.size(),
          "trips", trips
  );
 }

 @GetMapping("/lift/trips")
 public List<Map<String, Object>> trips() {
  return service.trips();
 }

 @GetMapping("/lift/picking-logs")
 public List<Map<String, Object>> logs() {
  return service.logs();
 }

 @GetMapping("/analytics")
 public Map<String, Object> analytics() {
  return service.analytics();
 }
}
