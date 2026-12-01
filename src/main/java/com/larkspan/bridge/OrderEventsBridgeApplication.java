package com.larkspan.bridge;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jms.annotation.EnableJms;

@SpringBootApplication
@EnableJms
public class OrderEventsBridgeApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderEventsBridgeApplication.class, args);
    }
}
