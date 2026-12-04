package com.medicitas.worker;
public record DispatchEvent(long eventId,int eventVersion,long notificationId,int attempt) {
    public boolean valid(){return eventId>0 && eventVersion==1 && notificationId>0 && attempt>=0 && attempt<=100;}
}
