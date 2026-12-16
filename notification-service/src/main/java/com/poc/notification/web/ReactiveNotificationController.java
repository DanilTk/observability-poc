package com.poc.notification.web;

import com.poc.notification.domain.Notification;
import com.poc.notification.domain.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;

/**
 * Reactive return types (Mono / Flux / SSE) on top of Spring MVC. JPA is blocking, so every repository call is moved
 * to the boundedElastic scheduler. This is "reactive API", not end-to-end non-blocking (that would need R2DBC + WebFlux,
 * which is what order-service does).
 */
@RestController
@RequestMapping("/api/reactive/notifications")
public class ReactiveNotificationController {

    private static final Logger log = LoggerFactory.getLogger(ReactiveNotificationController.class);

    private final NotificationRepository repository;

    public ReactiveNotificationController(NotificationRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public Flux<Notification> list() {
        return Mono.fromCallable(() -> {
                    log.info("Reactive list notifications");
                    return repository.findAll();
                })
                .subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(Flux::fromIterable);
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<Notification>> get(@PathVariable Long id) {
        return Mono.fromCallable(() -> repository.findById(id))
                .subscribeOn(Schedulers.boundedElastic())
                .map(opt -> opt.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build()));
    }

    /** SSE: pushes notifications created since the previous tick, every 2 seconds. */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<Notification> stream() {
        return Flux.defer(() -> {
            // start from "now": only notifications created after the client connected are pushed
            long[] lastSeenId = {repository.findTopByOrderByIdDesc().map(Notification::getId).orElse(0L)};
            return Flux.interval(Duration.ofSeconds(2))
                    .concatMap(tick -> Mono.fromCallable(() -> repository.findByIdGreaterThanOrderByIdAsc(lastSeenId[0]))
                            .subscribeOn(Schedulers.boundedElastic())
                            .flatMapMany(Flux::fromIterable))
                    .doOnNext(n -> lastSeenId[0] = n.getId());
        });
    }
}
