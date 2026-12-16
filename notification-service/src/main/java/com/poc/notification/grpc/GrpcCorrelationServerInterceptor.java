package com.poc.notification.grpc;

import com.poc.notification.observability.Correlation;
import io.grpc.ForwardingServerCallListener;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import org.slf4j.MDC;
import org.springframework.grpc.server.GlobalServerInterceptor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Reads x-correlation-id from gRPC metadata and keeps it in the MDC for every callback of the call. */
@Component
@GlobalServerInterceptor
public class GrpcCorrelationServerInterceptor implements ServerInterceptor {

    static final Metadata.Key<String> KEY = Metadata.Key.of("x-correlation-id", Metadata.ASCII_STRING_MARSHALLER);

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(ServerCall<ReqT, RespT> call, Metadata headers,
                                                                  ServerCallHandler<ReqT, RespT> next) {
        String id = headers.get(KEY);
        String correlationId = id != null ? id : UUID.randomUUID().toString();
        ServerCall.Listener<ReqT> delegate;
        try (var ignored = MDC.putCloseable(Correlation.MDC_KEY, correlationId)) {
            delegate = next.startCall(call, headers);
        }
        return new ForwardingServerCallListener.SimpleForwardingServerCallListener<>(delegate) {
            @Override
            public void onMessage(ReqT message) {
                with(() -> super.onMessage(message));
            }

            @Override
            public void onHalfClose() {
                with(super::onHalfClose);
            }

            @Override
            public void onCancel() {
                with(super::onCancel);
            }

            @Override
            public void onComplete() {
                with(super::onComplete);
            }

            private void with(Runnable r) {
                try (var ignored = MDC.putCloseable(Correlation.MDC_KEY, correlationId)) {
                    r.run();
                }
            }
        };
    }
}
