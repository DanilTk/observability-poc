package com.poc.order.domain;

import com.poc.order.event.OrderCreatedEvent;
import com.poc.order.event.Topics;
import com.poc.order.kafka.CorrelatedPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository repository;
    private final CorrelatedPublisher publisher;

    public OrderService(OrderRepository repository, CorrelatedPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public Mono<Order> create(String customer, String item, double amount) {
        Order order = new Order();
        order.setCustomer(customer);
        order.setItem(item);
        order.setAmount(amount);
        order.setStatus("CREATED");
        order.setCreatedAt(Instant.now());

        return repository.save(order)
                .doOnNext(saved -> log.info("Order {} saved for customer={}", saved.getId(), saved.getCustomer()))
                .flatMap(saved -> Mono.fromFuture(publisher.publish(Topics.ORDER_EVENTS, String.valueOf(saved.getId()),
                                new OrderCreatedEvent(saved.getId(), saved.getCustomer(), saved.getItem(),
                                        saved.getAmount(), saved.getCreatedAt().toString())))
                        .thenReturn(saved));
    }

    public Flux<Order> findAll() {
        return repository.findAll();
    }

    public Mono<Order> findById(Long id) {
        return repository.findById(id);
    }

    public Mono<Void> markNotified(Long orderId) {
        return repository.findById(orderId)
                .flatMap(order -> {
                    order.setStatus("NOTIFIED");
                    return repository.save(order);
                })
                .doOnNext(o -> log.info("Order {} marked NOTIFIED", o.getId()))
                .switchIfEmpty(Mono.fromRunnable(() -> log.warn("Notification for unknown order {}", orderId)))
                .then();
    }
}
