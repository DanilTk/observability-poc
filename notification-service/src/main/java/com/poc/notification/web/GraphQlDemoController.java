package com.poc.notification.web;

import com.poc.notification.domain.Notification;
import com.poc.notification.domain.NotificationRepository;
import com.poc.notification.graphql.OrderGraphQlClient;
import com.poc.notification.graphql.OrderGraphQlClient.OrderView;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** REST entry points that call order-service over GraphQL. */
@RestController
@RequestMapping("/api/graphql")
public class GraphQlDemoController {

    private final NotificationRepository repository;
    private final OrderGraphQlClient orders;

    public GraphQlDemoController(NotificationRepository repository, OrderGraphQlClient orders) {
        this.repository = repository;
        this.orders = orders;
    }

    /** A notification together with its order, fetched from order-service via GraphQL. */
    @GetMapping("/notifications/{id}/order")
    public ResponseEntity<Map<String, Object>> notificationWithOrder(@PathVariable Long id) {
        Notification n = repository.findById(id).orElse(null);
        if (n == null) {
            return ResponseEntity.notFound().build();
        }
        OrderView order = n.getOrderId() == null ? null : orders.order(n.getOrderId());
        return ResponseEntity.ok(Map.of("notification", n, "order", order == null ? Map.of() : order));
    }

    @GetMapping("/orders")
    public List<OrderView> orders(@RequestParam(required = false) String status) {
        return orders.orders(status);
    }
}
