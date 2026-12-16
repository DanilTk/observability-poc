package com.poc.order.grpc;

import io.grpc.ManagedChannel;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Blocking gRPC client for notification-service (callers move it off the event loop). */
@Component
public class NotificationGrpcClient {

    private final NotificationQueryGrpc.NotificationQueryBlockingStub stub;

    public NotificationGrpcClient(GrpcChannelFactory channels) {
        ManagedChannel channel = channels.createChannel("notification");
        this.stub = NotificationQueryGrpc.newBlockingStub(channel);
    }

    public List<NotificationMsg> getByOrder(long orderId) {
        return stub.withDeadlineAfter(3, TimeUnit.SECONDS)
                .getByOrder(OrderRef.newBuilder().setOrderId(orderId).build())
                .getNotificationsList();
    }

    public Iterator<NotificationMsg> streamRecent(int limit) {
        return stub.withDeadlineAfter(5, TimeUnit.SECONDS)
                .streamRecent(RecentRequest.newBuilder().setLimit(limit).build());
    }
}
