package com.example.integration.soap;

import javax.jws.WebService;

@WebService(endpointInterface = "com.example.integration.soap.HelloService",
            targetNamespace = "http://example.com/integration/soap",
            serviceName = "HelloService")
public class HelloServiceImpl implements HelloService {
    @Override
    public String sayHello(String name) {
        return "Hello, " + name + "!";
    }
}

