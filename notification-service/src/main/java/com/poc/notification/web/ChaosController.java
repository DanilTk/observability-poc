package com.poc.notification.web;

import com.poc.notification.observability.ThreadTrouble;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/chaos")
public class ChaosController {

    private final JdbcTemplate jdbc;

    public ChaosController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Runs "select pg_sleep(x)" so you can see slow SQL in the SQL dashboard and in the SLOW_SQL log. */
    @GetMapping("/slow-sql")
    public Map<String, Object> slowSql(@RequestParam(defaultValue = "400") long ms) {
        jdbc.query("select pg_sleep(?)", rs -> {
        }, ms / 1000.0);
        return Map.of("sleptMs", ms);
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
