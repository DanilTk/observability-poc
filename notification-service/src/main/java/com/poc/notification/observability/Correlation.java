package com.poc.notification.observability;

import org.slf4j.MDC;

import java.util.UUID;

/** Single place that knows how the correlation id is named in HTTP headers, Kafka headers and the MDC. */
public final class Correlation {

    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";
    /** Request method / path are kept in the MDC so every log line written during a request can be tied to its endpoint. */
    public static final String HTTP_METHOD = "httpMethod";
    public static final String HTTP_PATH = "httpPath";

    private Correlation() {
    }

    public static String current() {
        return MDC.get(MDC_KEY);
    }

    public static String currentOrNew() {
        String id = current();
        return id != null ? id : UUID.randomUUID().toString();
    }
}
