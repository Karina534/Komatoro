package org.project.komatoroproductivity.repository;

import org.project.komatoroproductivity.model.TomatoSessionEvent;
import org.project.komatoroproductivity.model.TomatoSessionEventType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ITomatoSessionEventRepo extends JpaRepository<TomatoSessionEvent, Long> {
    Optional<TomatoSessionEvent> findFirstByTomatoSession_IdAndEventTypeOrderByCreatedAtDesc(Long sessionId, TomatoSessionEventType eventType);
}
