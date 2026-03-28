package com.example.studyspring.camel;

import org.apache.camel.main.Main;

/**
 * Start the idempotent + DLQ demo and send a few sample messages.
 */
public class CamelIdempotentDemoMain {
    public static void main(String[] args) throws Exception {
        Main main = new Main();
        main.configure().addRoutesBuilder(new IdempotentDlqRoute());
        System.out.println("Starting Idempotent + DLQ demo on port 8082...");

        // Start Camel in a separate thread so we can send test messages after startup.
        Thread t = new Thread(() -> {
            try {
                main.run();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, "camel-main-thread");
        t.setDaemon(false);
        t.start();

        // Give server a moment to start
        Thread.sleep(1500);

        System.out.println("Demo ready. You can POST JSON to http://localhost:8082/idempotent with optional messageId header.");
        System.out.println("Example (PowerShell): curl -Method POST -ContentType 'application/json' -Body '{\"messageId\":\"m1\",\"payload\":\"x\"}' http://localhost:8082/idempotent");
    }
}

