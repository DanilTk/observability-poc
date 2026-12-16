package com.poc.notification.observability;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.zalando.logbook.Correlation;
import org.zalando.logbook.HttpLogWriter;
import org.zalando.logbook.Precorrelation;

/** Routes Logbook's JSON request/response lines to named loggers (same idea as the uam project). */
public class LogbookWriter implements HttpLogWriter {

    private final Logger requestLogger = LoggerFactory.getLogger("REQUEST_LOGGER");
    private final Logger responseLogger = LoggerFactory.getLogger("RESPONSE_LOGGER");

    @Override
    public void write(Precorrelation precorrelation, String request) {
        requestLogger.info(request);
    }

    @Override
    public void write(Correlation correlation, String response) {
        responseLogger.info(response);
    }
}
