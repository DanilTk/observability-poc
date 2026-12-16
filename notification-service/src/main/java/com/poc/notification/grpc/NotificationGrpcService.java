package com.poc.notification.grpc;

import com.poc.notification.domain.Notification;
import com.poc.notification.domain.NotificationRepository;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/** gRPC server side. order-service calls this; metrics come from the Micrometer gRPC observation interceptor. */
@Service
public class NotificationGrpcService extends NotificationQueryGrpc.NotificationQueryImplBase {

    private static final Logger log = LoggerFactory.getLogger(NotificationGrpcService.class);

    private final NotificationRepository repository;

    public NotificationGrpcService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Override
    public void getByOrder(OrderRef request, StreamObserver<NotificationList> responseObserver) {
        long orderId = request.getOrderId();
        log.info("gRPC GetByOrder orderId={}", orderId);
        // Demo hooks so the dashboards have errors / slow calls to show.
        if (orderId <= 0 && orderId != -1) {
            responseObserver.onError(Status.INVALID_ARGUMENT.withDescription("orderId must be positive").asRuntimeException());
            return;
        }
        if (orderId == -1) {
            sleep(800);
            responseObserver.onError(Status.INTERNAL.withDescription("simulated failure").asRuntimeException());
            return;
        }
        NotificationList.Builder list = NotificationList.newBuilder();
        repository.findByOrderIdOrderByIdAsc(orderId).forEach(n -> list.addNotifications(toMsg(n)));
        responseObserver.onNext(list.build());
        responseObserver.onCompleted();
    }

    @Override
    public void streamRecent(RecentRequest request, StreamObserver<NotificationMsg> responseObserver) {
        int limit = request.getLimit() <= 0 ? 10 : Math.min(request.getLimit(), 1000);
        log.info("gRPC StreamRecent limit={}", limit);
        repository.findAll(PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "id")))
                .forEach(n -> responseObserver.onNext(toMsg(n)));
        responseObserver.onCompleted();
    }

    private static NotificationMsg toMsg(Notification n) {
        return NotificationMsg.newBuilder()
                .setId(n.getId())
                .setOrderId(n.getOrderId() == null ? 0 : n.getOrderId())
                .setChannel(n.getChannel() == null ? "" : n.getChannel())
                .setMessage(n.getMessage() == null ? "" : n.getMessage())
                .setCreatedAt(n.getCreatedAt().toString())
                .build();
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
