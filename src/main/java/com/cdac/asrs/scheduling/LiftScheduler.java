package com.cdac.asrs.scheduling;
import java.util.List;
public interface LiftScheduler {
 String getName();
 List<Integer> schedule(int currentFloor,List<Integer> requestedFloors);
}