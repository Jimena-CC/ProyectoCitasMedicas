package com.medicitas.worker;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.LoggerFactory;
import java.util.UUID;
@Service
@Profile("broker-consumer")
public class DispatchHandler {
 private final JdbcTemplate jdbc;
 private final boolean fail;
 private final int maxAttempts, retryMinutes;
 public DispatchHandler(JdbcTemplate jdbc, @Value("${messaging.simulate-failure:false}") boolean fail,
 @Value("${messaging.max-attempts:3}") int maxAttempts, @Value("${messaging.retry-minutes:10}") int retryMinutes) {
 if(maxAttempts<1 || maxAttempts>100 || retryMinutes<1) throw new IllegalArgumentException("Configuracion de reintentos invalida");
 this.jdbc=jdbc; this.fail=fail; this.maxAttempts=maxAttempts; this.retryMinutes=retryMinutes;
 }
 @Transactional public boolean dispatch(long id,int attempt) {
 var rows=jdbc.queryForList("SELECT n.type,n.channel,a.status AS appointment_status FROM notification n JOIN appointment a ON a.id=n.appointment_id WHERE n.id=? AND n.attempts=? AND n.status='PENDING' AND n.scheduled_for<=now() FOR UPDATE OF n",id,attempt);
 if(rows.isEmpty()) return false;
 var row=rows.getFirst();
 if(!"CANCELLATION".equals(row.get("type")) && !"BOOKED".equals(row.get("appointment_status"))) {
 jdbc.update("UPDATE notification SET status='CANCELLED' WHERE id=?",id); return true;
 }
 if(fail) {
 jdbc.update("UPDATE notification SET attempts=attempts+1,error_detail='Falla simulada del proveedor',status=CASE WHEN attempts+1>=? THEN 'FAILED' ELSE 'PENDING' END,scheduled_for=CASE WHEN attempts+1>=? THEN scheduled_for ELSE now()+make_interval(mins => ?) END WHERE id=?",maxAttempts,maxAttempts,retryMinutes,id);
 LoggerFactory.getLogger(getClass()).warn("Fallo simulado notificationId={} intento={}",id,attempt+1);
 } else {
 String provider="SIM-"+UUID.randomUUID().toString().substring(0,8).toUpperCase(java.util.Locale.ROOT);
 jdbc.update("UPDATE notification SET status='SENT',attempts=attempts+1,sent_at=now(),provider_message_id=?,error_detail=NULL WHERE id=?",provider,id);
 LoggerFactory.getLogger(getClass()).info("Notificacion simulada id={} canal={}",id,row.get("channel"));
 }
 return true;
 }
}
