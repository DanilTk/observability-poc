package com.poc.order.web;

import com.poc.order.observability.Correlation;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.reactive.HttpHandlerDecoratorFactory;

import java.util.UUID;

/**
 * Reads (or creates) the correlation id, echoes it on the response and puts it, together with the HTTP method and path,
 * into the Reactor context (ReactorMdcPropagation copies them into the MDC on every thread hop).
 *
 * This wraps the *whole* HTTP handler instead of being a WebFilter: error responses (5xx, ResponseStatusException) are
 * written by the exception handlers, which run outside the WebFilter chain. As a WebFilter the Logbook response line of
 * a failed request had no correlation id / method / path, which are exactly the lines you want when drilling into errors.
 */
@Configuration
public class CorrelationHttpHandlerConfig {

    @Bean
    HttpHandlerDecoratorFactory correlationHandlerDecorator() {
        return handler -> (request, response) -> {
            String id = request.getHeaders().getFirst(Correlation.HEADER);
            if (id == null || id.isBlank()) {
                id = UUID.randomUUID().toString();
            }
            response.getHeaders().set(Correlation.HEADER, id);
            String correlationId = id;
            String method = request.getMethod().name();
            String path = request.getURI().getPath();
            return handler.handle(request, response).contextWrite(ctx -> ctx
                    .put(Correlation.MDC_KEY, correlationId)
                    .put(Correlation.HTTP_METHOD, method)
                    .put(Correlation.HTTP_PATH, path));
        };
    }
}
