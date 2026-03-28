package com.example.studyspring.camel;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;

import java.util.Map;
import java.util.Random;

/**
 * Route demonstrating idempotent consumer + DLQ.
 * - POST /idempotent -> processes message if not seen before
 * - Simulated random failure triggers retry then DLQ
 */
public class IdempotentDlqRoute extends RouteBuilder {

    private final IdempotentStore store = new IdempotentStore();
    private final Random random = new Random();

    @Override
    public void configure() throws Exception {
        // Dead letter channel: after retries send to seda:DLQ
        errorHandler(deadLetterChannel("seda:DLQ")
            .maximumRedeliveries(2)
            .redeliveryDelay(500)
        );

        // Consumer route
        from("netty-http:http://0.0.0.0:8082/idempotent?httpMethodRestrict=POST")
            .routeId("idempotent-route")
            .unmarshal().json(JsonLibrary.Jackson, Map.class)
            // extract messageId header or body.messageId
            .process(exchange -> {
                Map body = exchange.getIn().getBody(Map.class);
                Object mid = exchange.getIn().getHeader("messageId");
                if (mid == null) mid = body.get("messageId");
                if (mid == null) {
                    mid = java.util.UUID.randomUUID().toString();
                    body.put("messageId", mid);
                }
                exchange.getMessage().setHeader("messageId", mid);
            })
            // idempotent check using custom processor: markProcessed returns true if first time
            .process(exchange -> {
                String id = exchange.getIn().getHeader("messageId", String.class);
                boolean first = store.markProcessed(id);
                if (!first) {
                    // already processed -> short-circuit
                    exchange.getMessage().setBody(Map.of("status", "duplicate", "messageId", id));
                    exchange.getMessage().setHeader("Content-Type", "application/json");
                    exchange.setProperty("skipProcess", true);
                }
            })
            .choice()
                .when(simple("${exchangeProperty.skipProcess} == true"))
                    .log("Duplicate message ${header.messageId} ignored")
                .otherwise()
                    .process(exchange -> {
                        // simulate random failure to trigger retries and DLQ
                        int n = random.nextInt(10);
                        if (n < 3) { // 30% chance fail
                            throw new RuntimeException("simulated processing failure");
                        }
                        Map body = exchange.getIn().getBody(Map.class);
                        exchange.getMessage().setBody(Map.of("status", "processed", "messageId", body.get("messageId")));
                        exchange.getMessage().setHeader("Content-Type", "application/json");
                    })
            .end();

        // DLQ consumer route
        from("seda:DLQ")
            .routeId("dlq-route")
            .log("DLQ received message: ${body} - headers: ${headers}")
            .to("log:DLQStored");
    }
}

