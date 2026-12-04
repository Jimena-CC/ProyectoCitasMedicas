package com.medicitas.api.messaging;
import com.rabbitmq.client.*;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.SpanKind;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.slf4j.LoggerFactory;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
@Component
@Profile("broker-publisher")
public class AppointmentEventPublisher {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final BrokerConnection broker;
    private final MeterRegistry metrics;
    public AppointmentEventPublisher(JdbcTemplate jdbc,TransactionTemplate tx,BrokerConnection broker,MeterRegistry metrics){
        this.jdbc=jdbc;this.tx=tx;this.broker=broker;this.metrics=metrics;
        metrics.gauge("medicitas.appointment.outbox.pending",jdbc,j->j.queryForObject("SELECT count(*) FROM appointment_event_outbox WHERE published_at IS NULL",Long.class).doubleValue());
    }
    @Scheduled(fixedDelayString="${broker.domain-publish-interval-ms:3000}")
    public void publish(){
        try(Channel ch=broker.channel()){
            ch.confirmSelect();
            var returned=new AtomicBoolean();
            ch.addReturnListener((ReturnListener)(code,text,exchange,key,props,body)->returned.set(true));
            tx.executeWithoutResult(status->{
                var rows=jdbc.queryForList("SELECT id,event_type,payload::text AS body,traceparent FROM appointment_event_outbox WHERE published_at IS NULL ORDER BY id LIMIT 20 FOR UPDATE SKIP LOCKED");
                for(var row:rows){
                    long id=((Number)row.get("id")).longValue();String key=(String)row.get("event_type");
                    var span=GlobalOpenTelemetry.getTracer("medicitas.appointments").spanBuilder("appointment.event.publish").setSpanKind(SpanKind.PRODUCER).setParent(TraceContext.extract((String)row.get("traceparent"))).startSpan();
                    try(var scope=span.makeCurrent()){
                        returned.set(false);
                        ch.basicPublish(BrokerConnection.EXCHANGE,key,true,new AMQP.BasicProperties.Builder().deliveryMode(2).contentType("application/json").messageId("appointment-"+id).headers(TraceContext.headers()).build(),((String)row.get("body")).getBytes(StandardCharsets.UTF_8));
                        ch.waitForConfirmsOrDie(3000);
                        if(returned.get())throw new IllegalStateException("Evento de cita sin ruta");
                        jdbc.update("UPDATE appointment_event_outbox SET published_at=now() WHERE id=?",id);
                        metrics.counter("medicitas.appointment.events.published","type",key).increment();
                    }catch(Exception e){span.setStatus(StatusCode.ERROR);throw new IllegalStateException("Evento no confirmado",e);}finally{span.end();}
                }
            });
        }catch(Exception e){metrics.counter("medicitas.appointment.events.publish.errors").increment();LoggerFactory.getLogger(getClass()).warn("Eventos de cita pendientes: {}",e.getClass().getSimpleName());}
    }
}
