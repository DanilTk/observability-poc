package com.poc.order.web;

import com.poc.order.observability.Correlation;
import io.micrometer.context.ContextRegistry;
import jakarta.annotation.PostConstruct;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Hooks;

/**
 * Makes the correlation id (stored in the Reactor context by the WebFilter) visible in the MDC on whatever
 * thread a reactive operator happens to run on. Harmless in servlet apps.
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
