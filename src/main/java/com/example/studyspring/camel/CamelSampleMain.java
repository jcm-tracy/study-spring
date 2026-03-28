package com.example.studyspring.camel;

import org.apache.camel.main.Main;

/**
 * Simple Camel main to run the sample route.
 */
public class CamelSampleMain {
    public static void main(String[] args) throws Exception {
        Main main = new Main();
        main.configure().addRoutesBuilder(new SampleRoute());
        System.out.println("Starting Camel... (press Ctrl+C to terminate)");
        main.run(args);
    }
}

