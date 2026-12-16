package com.poc.order.web;

import com.poc.order.domain.Order;
import com.poc.order.domain.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** GraphQL server side (WebFlux). notification-service queries this. UI: http://localhost:8081/graphiql */
@Controller
public class OrderGraphQlController {

    private static final Logger log = LoggerFactory.getLogger(OrderGraphQlController.class);

    private final OrderService service;

    public OrderGraphQlController(OrderService service) {
        this.service = service;
    }

    @QueryMapping
    public Flux<Order> orders(@Argument String status) {
        log.info("GraphQL orders(status={})", status);
        return service.findAll().filter(o -> status == null || status.equalsIgnoreCase(o.getStatus()));
    }

    @QueryMapping
    public Mono<Order> order(@Argument Long id) {
        log.info("GraphQL order(id={})", id);
        return service.findById(id);
    }
}
