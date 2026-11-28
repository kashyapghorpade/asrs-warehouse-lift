package com.cdac.asrs.scheduling;
import java.util.*;
public class LookScheduler implements LiftScheduler {
 public String getName(){return "LOOK";}
 public List<Integer> schedule(int currentFloor,List<Integer> requests){
  TreeSet<Integer> floors=CLookScheduler.validated(requests); List<Integer> route=new ArrayList<>();
  floors.stream().filter(f->f>=currentFloor).forEach(route::add);
  floors.descendingSet().stream().filter(f->f<currentFloor).forEach(route::add);
  return route;
 }
}