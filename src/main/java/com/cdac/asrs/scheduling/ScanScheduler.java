
package com.cdac.asrs.scheduling;

import java.util.*;

public class ScanScheduler implements LiftScheduler {

 public String getName() {
  return "SCAN";
 }

 public List<Integer> schedule(int currentFloor, List<Integer> requests) {
  TreeSet<Integer> floors = CLookScheduler.validated(requests);

  List<Integer> route = new ArrayList<>();

  floors.stream()
          .filter(f -> f >= currentFloor)
          .forEach(route::add);

  if (!route.isEmpty() && route.get(route.size() - 1) < 20) {
   route.add(20);
  }

  floors.descendingSet().stream()
          .filter(f -> f < currentFloor)
          .forEach(route::add);

  return route;
 }
}
