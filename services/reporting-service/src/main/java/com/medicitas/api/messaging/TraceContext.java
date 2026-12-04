package com.medicitas.api.messaging;
import io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.propagation.TextMapGetter;
import java.util.Map;
import java.util.HashMap;
import java.util.List;
final class TraceContext {
    static Context extract(String value) {
        if (value == null) return Context.root();
        return W3CTraceContextPropagator.getInstance().extract(Context.root(), Map.of("traceparent",value), new TextMapGetter<Map<String,String>>() {
            public Iterable<String> keys(Map<String,String> carrier) { return carrier.keySet(); }
            public String get(Map<String,String> carrier,String key) { return carrier == null ? null : carrier.get(key); }
        });
    }
    static Map<String,Object> headers() {
        Map<String,Object> headers = new HashMap<>();
        W3CTraceContextPropagator.getInstance().inject(Context.current(),headers,(carrier,key,value)->carrier.put(key,value));
        return headers;
    }
}
