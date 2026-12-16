package com.poc.notification.graphql;

import com.poc.notification.observability.Correlation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.client.HttpSyncGraphQlClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * GraphQL client for order-service. Built from the auto-configured RestClient.Builder so the call is observed
 * (http.client.requests) and carries the trace context; the correlation id is added as a header.
 */
@Component
public class OrderGraphQlClient {

    public record OrderView(String id, String customer, String item, double amount, String status, String createdAt) {
    }

    private final HttpSyncGraphQlClient client;

    public OrderGraphQlClient(RestClient.Builder builder, @Value("${order-service.graphql.url}") String url) {
        RestClient rest = builder.clone()
                .baseUrl(url)
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().set(Correlation.HEADER, Correlation.currentOrNew());
                    return execution.execute(request, body);
                })
                .build();
        this.client = HttpSyncGraphQlClient.create(rest);
    }

    public OrderView order(long id) {
        return client.document("query($id: ID!) { order(id: $id) { id customer item amount status createdAt } }")
                .variable("id", id)
                .retrieveSync("order")
                .toEntity(OrderView.class);
    }

    public List<OrderView> orders(String status) {
        return client.document("query($status: String) { orders(status: $status) { id customer item amount status createdAt } }")
                .variable("status", status)
                .retrieveSync("orders")
                .toEntityList(OrderView.class);
    }
}
