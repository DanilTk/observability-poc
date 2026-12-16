package com.poc.order.web;

import com.poc.order.grpc.NotificationGrpcClient;
import com.poc.order.grpc.NotificationMsg;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

/** REST entry points that fan out to notification-service over gRPC. */
@RestController
@RequestMapping("/api/grpc")
public class GrpcDemoController {

    public record NotificationView(long id, long orderId, String channel, String message, String createdAt) {
        static NotificationView of(NotificationMsg m) {
            return new NotificationView(m.getId(), m.getOrderId(), m.getChannel(), m.getMessage(), m.getCreatedAt());
        }
    }

    private final NotificationGrpcClient client;

    public GrpcDemoController(NotificationGrpcClient client) {
        this.client = client;
    }

    /** Unary call. Try id=0 (INVALID_ARGUMENT) and id=-1 (slow + INTERNAL) to see errors in the dashboards. */
    @GetMapping("/orders/{id}/notifications")
    public Mono<List<NotificationView>> byOrder(@PathVariable long id) {
        return Mono.fromCallable(() -> client.getByOrder(id).stream().map(NotificationView::of).toList())
                .subscribeOn(Schedulers.boundedElastic())
                .onErrorMap(StatusRuntimeException.class, GrpcDemoController::translate);
    }

    /** Server-streaming call exposed as a Flux. */
    @GetMapping("/notifications/recent")
    public Flux<NotificationView> recent(@RequestParam(defaultValue = "5") int limit) {
        return Flux.fromIterable(() -> client.streamRecent(limit))
                .map(NotificationView::of)
                .subscribeOn(Schedulers.boundedElastic())
                .onErrorMap(StatusRuntimeException.class, GrpcDemoController::translate);
    }

    private static ResponseStatusException translate(StatusRuntimeException e) {
        Status.Code code = e.getStatus().getCode();
        HttpStatus http = code == Status.Code.INVALID_ARGUMENT ? HttpStatus.BAD_REQUEST
                : code == Status.Code.DEADLINE_EXCEEDED ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.BAD_GATEWAY;
        return new ResponseStatusException(http, "gRPC " + code + ": " + e.getStatus().getDescription());
    }
}
