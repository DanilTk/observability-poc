package com.poc.notification.web;

import com.poc.notification.observability.Correlation;
import io.micrometer.context.ContextRegistry;
import jakarta.annotation.PostConstruct;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Hooks;

/**
 * The servlet filter puts the correlation id in the MDC of the request thread. Reactive pipelines hop to other threads
 * (boundedElastic), so capture it at subscription time and restore it on whichever thread runs an operator.
 */
@Component
public class ReactorMdcPropagation {

    @PostConstruct
    void register() {
        for (String key : new String[]{Correlation.MDC_KEY, Correlation.HTTP_METHOD, Correlation.HTTP_PATH}) {
            ContextRegistry.getInstance().registerThreadLocalAccessor(
                    key,
                    () -> MDC.get(key),
                    value -> MDC.put(key, value),
                    () -> MDC.remove(key));
        }
        Hooks.enableAutomaticContextPropagation();
    }
}
