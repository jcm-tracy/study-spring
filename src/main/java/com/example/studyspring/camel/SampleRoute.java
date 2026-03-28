package com.example.studyspring.camel;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;

import java.util.Map;

/**
 * A minimal route that exposes a Netty HTTP endpoint and logs the payload.
 */
public class SampleRoute extends RouteBuilder {

    @Override
    public void configure() throws Exception {
        // simple error handler
        errorHandler(defaultErrorHandler());

        // Direct netty-http endpoint to receive POST JSON
        from("netty-http:http://0.0.0.0:8081/api/echo?httpMethodRestrict=POST")
            .routeId("http-echo")
            .unmarshal().json(JsonLibrary.Jackson, Map.class)
            .process(exchange -> {
                Map body = exchange.getIn().getBody(Map.class);
                // add traceId if missing
                body.putIfAbsent("traceId", java.util.UUID.randomUUID().toString());
                exchange.getMessage().setBody(body);
            })
            .log("Received message: ${body}")
            .marshal().json(JsonLibrary.Jackson)
            .setHeader("Content-Type", constant("application/json"));
    }
}
