package com.cdac.asrs.scheduling;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class SchedulerTest {
 private final List<Integer> requests=List.of(18,3,12,5,5,3);
 @Test void clookSortsAndDeduplicates(){assertEquals(List.of(3,5,12,18),new CLookScheduler().schedule(0,requests));}
 @Test void clookWrapsAtIntermediateHead(){assertEquals(List.of(12,18,3,5),new CLookScheduler().schedule(10,requests));}
 @Test void lookReversesAtLastRequest(){assertEquals(List.of(12,18,5,3),new LookScheduler().schedule(10,requests));}
 @Test void invalidFloorRejected(){assertThrows(IllegalArgumentException.class,()->new CLookScheduler().schedule(0,List.of(21)));}
 @Test void emptyQueue(){assertTrue(new CLookScheduler().schedule(0,List.of()).isEmpty());}
}