package com.poc.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class OrderServiceApplication {
    public static void main(String[] args) {
        reactor.core.scheduler.Schedulers.enableMetrics();   // reactor.scheduler.* metrics for boundedElastic/parallel
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}
