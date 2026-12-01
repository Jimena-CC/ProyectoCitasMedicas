package com.medicitas.api.messaging;
import com.rabbitmq.client.*;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.json.JsonMapper;
@Component
public class AppointmentEventConsumer {
    private final BrokerConnection broker;
    private final AppointmentEventStore store;
    private final JsonMapper json;
    private final MeterRegistry metrics;
    public AppointmentEventConsumer(BrokerConnection broker,AppointmentEventStore store,JsonMapper json,MeterRegistry metrics){this.broker=broker;this.store=store;this.json=json;this.metrics=metrics;}
    @Scheduled(fixedDelayString="${broker.consume-interval-ms:1000}")
    public void consume(){
        try(Channel ch=broker.channel()){
            for(int i=0;i<50;i++){
                GetResponse msg=ch.basicGet(BrokerConnection.QUEUE,false);
                if(msg==null)return;
                long tag=msg.getEnvelope().getDeliveryTag();
                AppointmentEvent event;
                try{event=json.readValue(msg.getBody(),AppointmentEvent.class);}catch(Exception ex){ch.basicReject(tag,false);metrics.counter("medicitas.reporting.events.invalid").increment();continue;}
                if(event==null||!event.valid()||!event.eventType().equals(msg.getEnvelope().getRoutingKey())){ch.basicReject(tag,false);metrics.counter("medicitas.reporting.events.invalid").increment();continue;}
                var headers=msg.getProps().getHeaders();Object parent=headers==null?null:headers.get("traceparent");
                var span=GlobalOpenTelemetry.getTracer("medicitas.reporting").spanBuilder("appointment.event.record").setSpanKind(SpanKind.CONSUMER).setParent(TraceContext.extract(parent==null?null:parent.toString())).startSpan();
                try(var scope=span.makeCurrent()){
                    boolean inserted=store.record(event);ch.basicAck(tag,false);
                    metrics.counter("medicitas.reporting.events","type",event.eventType(),"result",inserted?"recorded":"duplicate").increment();
                }catch(Exception e){span.setStatus(StatusCode.ERROR);ch.basicNack(tag,false,true);metrics.counter("medicitas.reporting.events.errors").increment();return;}finally{span.end();}
            }
        }catch(Exception e){LoggerFactory.getLogger(getClass()).warn("Consumo de eventos de citas no disponible: {}",e.getClass().getSimpleName());}
    }
}
