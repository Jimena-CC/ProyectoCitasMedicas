package com.medicitas.api.messaging;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@Profile("broker-publisher")
public class NotificationStateService {
    private final JdbcTemplate jdbc;
    public NotificationStateService(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @Transactional
    public String apply(InternalNotificationController.Outcome r){
        var event=jdbc.queryForList("SELECT outcome FROM notification_outbox WHERE id=? AND notification_id=? AND attempt=? FOR UPDATE",r.eventId(),r.notificationId(),r.attempt());
        if(event.isEmpty())return "ignored";
        String previous=(String)event.getFirst().get("outcome");
        if(previous!=null)return previous;
        var rows=jdbc.queryForList("SELECT n.type,a.status AS appointment_status FROM notification n JOIN appointment a ON a.id=n.appointment_id WHERE n.id=? AND n.attempts=? AND n.status='PENDING' AND n.scheduled_for<=now() FOR UPDATE OF n",r.notificationId(),r.attempt());
        String result;
        if(rows.isEmpty())result="ignored";
        else if(!"CANCELLATION".equals(rows.getFirst().get("type")) && !"BOOKED".equals(rows.getFirst().get("appointment_status"))) {
            jdbc.update("UPDATE notification SET status='CANCELLED' WHERE id=?",r.notificationId());result="cancelled";
        } else if(r.simulatedFailure()) {
            jdbc.update("UPDATE notification SET attempts=attempts+1,error_detail='Falla simulada del proveedor',status=CASE WHEN attempts+1>=? THEN 'FAILED' ELSE 'PENDING' END,scheduled_for=CASE WHEN attempts+1>=? THEN scheduled_for ELSE now()+make_interval(mins => ?) END WHERE id=?",r.maxAttempts(),r.maxAttempts(),r.retryMinutes(),r.notificationId());
            result=r.attempt()+1>=r.maxAttempts()?"failed":"retry";
        } else {
            jdbc.update("UPDATE notification SET status='SENT',attempts=attempts+1,sent_at=now(),provider_message_id=?,error_detail=NULL WHERE id=?","SIM-"+r.eventId(),r.notificationId());result="sent";
        }
        jdbc.update("UPDATE notification_outbox SET outcome=? WHERE id=?",result,r.eventId());
        return result;
    }
}
