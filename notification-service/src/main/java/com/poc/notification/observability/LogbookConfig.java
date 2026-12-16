package com.poc.notification.observability;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.zalando.logbook.HeaderFilter;
import org.zalando.logbook.Logbook;
import org.zalando.logbook.core.BodyOnlyIfStatusAtLeastStrategy;
import org.zalando.logbook.core.Conditions;
import org.zalando.logbook.core.DefaultSink;
import org.zalando.logbook.core.HeaderFilters;
import org.zalando.logbook.json.JsonHttpLogFormatter;

import static org.zalando.logbook.core.Conditions.requestTo;

/**
 * One Logbook definition shared by the servlet and the WebFlux app: JSON lines written to the
 * REQUEST_LOGGER / RESPONSE_LOGGER loggers, sensitive headers removed, actuator noise excluded.
 */
@Configuration
public class LogbookConfig {

    @Bean
    public Logbook logbook(@Value("${observability.logbook.bodies:errors}") String bodies) {
        // High load: buffering + serialising every body is the expensive part of HTTP logging.
        // Default = metadata/headers always, bodies only for 4xx/5xx. Set observability.logbook.bodies=all to log everything.
        var strategy = "all".equals(bodies) ? new org.zalando.logbook.core.DefaultStrategy()
                : new BodyOnlyIfStatusAtLeastStrategy(400);
        HeaderFilter headerFilter = HeaderFilters.replaceHeaders(
                name -> name.equalsIgnoreCase("Authorization") || name.equalsIgnoreCase("Cookie")
                        || name.equalsIgnoreCase("Set-Cookie"),
                "XXX");
        return Logbook.builder()
                .headerFilter(headerFilter)
                .condition(Conditions.exclude(requestTo("/actuator/**"), requestTo("/error/**")))
                .strategy(strategy)
                .sink(new DefaultSink(new JsonHttpLogFormatter(), new LogbookWriter()))
                .build();
    }
}
