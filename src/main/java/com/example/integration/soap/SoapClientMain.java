package com.example.integration.soap;

import javax.xml.namespace.QName;
import javax.xml.ws.Service;
import java.net.URL;

public class SoapClientMain {
    public static void main(String[] args) throws Exception {
        URL wsdlUrl = new URL("http://localhost:8088/hello?wsdl");
        QName serviceName = new QName("http://example.com/integration/soap", "HelloService");
        Service service = Service.create(wsdlUrl, serviceName);
        HelloService proxy = service.getPort(HelloService.class);
        String resp = proxy.sayHello("Tester");
        System.out.println("Response from SOAP service: " + resp);
    }
}

