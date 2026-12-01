package com.medicitas.api.messaging;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AppointmentEventTest {
 @Test void checksEventContract(){
  assertTrue(new AppointmentEvent(1,1,"appointment.created.v1",1,"BOOKED","2026-12-01T10:00:00Z").valid());
  assertFalse(new AppointmentEvent(1,1,"appointment.created.v1",1,"CANCELLED","2026-12-01T10:00:00Z").valid());
  assertFalse(new AppointmentEvent(1,2,"appointment.created.v1",1,"BOOKED","2026-12-01T10:00:00Z").valid());
 }
}
