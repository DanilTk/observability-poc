package com.poc.order.web;

import com.poc.order.observability.ThreadTrouble;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;

/** Endpoints to make dashboards interesting: latency, 5xx, error logs. */
@RestController
@RequestMapping("/api/chaos")
public class ChaosController {

    private final DatabaseClient db;

    public ChaosController(DatabaseClient db) {
        this.db = db;
    }

    /** Runs "select pg_sleep(x)" so you can see slow SQL in the SQL dashboard and in the SLOW_SQL log. */
    @GetMapping("/slow-sql")
    public Mono<Map<String, Object>> slowSql(@RequestParam(defaultValue = "400") long ms) {
        return db.sql("select pg_sleep(" + (ms / 1000.0) + ")").fetch().rowsUpdated().map(n -> Map.of("sleptMs", ms));
    }

    private static final Logger log = LoggerFactory.getLogger(ChaosController.class);

    @GetMapping("/slow")
    public Mono<Map<String, Object>> slow(@RequestParam(defaultValue = "1500") long ms) {
        log.warn("Slow endpoint called, sleeping {} ms", ms);
        return Mono.delay(Duration.ofMillis(ms)).map(x -> Map.of("sleptMs", ms));
    }

    @GetMapping("/error")
    public Mono<Void> error() {
        log.error("Deliberate failure requested", new IllegalStateException("boom"));
        return Mono.error(new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "boom"));
    }

    /** Real deadlock between two threads for {seconds}s: watch "Deadlocked threads" and the log. */
    @GetMapping("/deadlock")
    public Map<String, Object> deadlock(@RequestParam(defaultValue = "30") int seconds) {
        ThreadTrouble.deadlock(seconds);
        return Map.of("deadlockFor", seconds);
    }

    /** N threads blocked on one monitor for {seconds}s: "Blocked threads" + lock contention. */
    @GetMapping("/contention")
    public Map<String, Object> contention(@RequestParam(defaultValue = "20") int threads, @RequestParam(defaultValue = "20") int seconds) {
        ThreadTrouble.contention(threads, seconds);
        return Map.of("threads", threads, "seconds", seconds);
    }
}
