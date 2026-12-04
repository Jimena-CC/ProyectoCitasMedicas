package com.medicitas.worker;
import com.rabbitmq.client.*;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
@Component
@Profile("dlq-replay")
public class DlqReplay implements ApplicationRunner {
    private final BrokerConnection broker;
    private final ConfigurableApplicationContext context;
    private final String kind;
    private final int limit;
    private final boolean confirm;
    public DlqReplay(BrokerConnection broker,ConfigurableApplicationContext context,@Value("${dlq.replay.kind:notification}") String kind,@Value("${dlq.replay.limit:20}") int limit,@Value("${dlq.replay.confirm:false}") boolean confirm){
        if(!Set.of("notification","reporting").contains(kind)||limit<1||limit>100)throw new IllegalArgumentException("Tipo de DLQ o límite inválido");
        this.broker=broker;this.context=context;this.kind=kind;this.limit=limit;this.confirm=confirm;
    }
    @Override public void run(org.springframework.boot.ApplicationArguments args) throws Exception {
        String queue=kind.equals("notification")?BrokerConnection.DLQ:"medicitas.reporting.appointments.dlq";
        try(Channel ch=broker.channel()){
            int count=ch.queueDeclarePassive(queue).getMessageCount();
            System.out.println("DLQ "+kind+": "+count+" mensaje(s). Confirmación="+confirm);
            if(confirm){
                var returned=new AtomicBoolean();ch.confirmSelect();ch.addReturnListener((ReturnListener)(code,text,exchange,key,props,body)->returned.set(true));
                for(int i=0;i<limit;i++){
                    var msg=ch.basicGet(queue,false);if(msg==null)break;
                    long tag=msg.getEnvelope().getDeliveryTag();
                    String key=kind.equals("notification")?BrokerConnection.KEY:reportingKey(msg);
                    if(key==null){ch.basicNack(tag,false,true);throw new IllegalStateException("No se puede determinar la ruta de origen; revisar manualmente");}
                    Map<String,Object> headers=new HashMap<>();var old=msg.getProps().getHeaders();
                    if(old!=null&&old.containsKey("traceparent"))headers.put("traceparent",old.get("traceparent"));
                    returned.set(false);
                    ch.basicPublish(BrokerConnection.EXCHANGE,key,true,new AMQP.BasicProperties.Builder().deliveryMode(2).contentType("application/json").messageId(msg.getProps().getMessageId()).headers(headers).build(),msg.getBody());
                    ch.waitForConfirmsOrDie(5000);
                    if(returned.get())throw new IllegalStateException("Reenvío sin ruta");
                    ch.basicAck(tag,false);System.out.println("Mensaje reenviado (sin exponer contenido)");
                }
            }
        }
        System.exit(SpringApplication.exit(context));
    }
    private String reportingKey(GetResponse msg){
        // x-death includes the original routing keys, set by RabbitMQ. Never trust a user-supplied routing key.
        var headers=msg.getProps().getHeaders();if(headers==null)return null;
        Object deaths=headers.get("x-death");if(!(deaths instanceof java.util.List<?> entries))return null;
        Set<String> allowed=Set.of("appointment.created.v1","appointment.rescheduled.v1","appointment.cancelled.v1","appointment.attendance-recorded.v1");
        for(Object entry:entries)if(entry instanceof Map<?,?> map){
            Object keys=map.get("routing-keys");if(keys instanceof java.util.List<?> list)for(Object key:list)if(key!=null&&allowed.contains(key.toString()))return key.toString();
        }
        return null;
    }
}
