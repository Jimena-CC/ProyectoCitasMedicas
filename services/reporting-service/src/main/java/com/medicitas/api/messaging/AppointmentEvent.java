package com.medicitas.api.messaging;
import java.time.OffsetDateTime;
import java.util.Set;
public record AppointmentEvent(long eventId,int eventVersion,String eventType,long appointmentId,String status,String occurredAt) {
    public boolean valid(){
        if(eventId<1||appointmentId<1||eventVersion!=1||eventType==null||status==null||occurredAt==null)return false;
        try{OffsetDateTime.parse(occurredAt);}catch(RuntimeException e){return false;}
        return switch(eventType){
            case "appointment.created.v1", "appointment.rescheduled.v1" -> status.equals("BOOKED");
            case "appointment.cancelled.v1" -> status.equals("CANCELLED");
            case "appointment.attendance-recorded.v1" -> Set.of("ATTENDED","NO_SHOW").contains(status);
            default -> false;
        };
    }
}
