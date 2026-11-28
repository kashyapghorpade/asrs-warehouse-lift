package com.cdac.asrs.scheduling;
import java.util.*;
public class CLookScheduler implements LiftScheduler {
 public String getName(){return "C-LOOK";}
 public List<Integer> schedule(int currentFloor,List<Integer> requests){
  TreeSet<Integer> floors=validated(requests); List<Integer> route=new ArrayList<>();
  floors.stream().filter(f->f>=currentFloor).forEach(route::add);
  floors.stream().filter(f->f<currentFloor).forEach(route::add);
  return route;
 }
 static TreeSet<Integer> validated(List<Integer> requests){
  TreeSet<Integer> floors=new TreeSet<>();
  for(Integer f:requests){if(f==null||f<1||f>20)throw new IllegalArgumentException("Floor must be between 1 and 20");floors.add(f);}
  return floors;
 }
}