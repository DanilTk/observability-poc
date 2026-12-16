package com.poc.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class NotificationServiceApplication {
    public static void main(String[] args) {
        reactor.core.scheduler.Schedulers.enableMetrics();   // reactor.scheduler.* metrics for boundedElastic/parallel
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
