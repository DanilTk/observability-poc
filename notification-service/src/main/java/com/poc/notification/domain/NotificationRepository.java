package com.poc.notification.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByIdGreaterThanOrderByIdAsc(Long id);

    Optional<Notification> findTopByOrderByIdDesc();

    List<Notification> findByOrderIdOrderByIdAsc(Long orderId);
}
