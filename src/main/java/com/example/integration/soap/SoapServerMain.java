package com.example.integration.soap;

import javax.xml.ws.Endpoint;

public class SoapServerMain {
    public static void main(String[] args) throws Exception {
        String address = "http://localhost:8088/hello";
        HelloServiceImpl implementor = new HelloServiceImpl();
        System.out.println("Publishing SOAP endpoint at: " + address);
        Endpoint.publish(address, implementor);
        System.out.println("SOAP endpoint published. Press Ctrl+C to exit.");
        // Keep the JVM alive
        Thread.currentThread().join();
    }
}

