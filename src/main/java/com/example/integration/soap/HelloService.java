package com.example.integration.soap;

import javax.jws.WebService;

@WebService(targetNamespace = "http://example.com/integration/soap", name = "HelloService")
public interface HelloService {
    String sayHello(String name);
}

