package org.project.komatoroproductivity.repository;

import org.project.komatoroproductivity.model.TomatoSession;
import org.project.komatoroproductivity.model.TomatoStatus;
import org.project.komatoroproductivity.model.TomatoType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ITomatoSessionRepository extends JpaRepository<TomatoSession, Long> {
    List<TomatoSession> findByUser_Id(Long id);
    List<TomatoSession> findByTask_Id(Long id);
    Optional<TomatoSession> findRunningSessionByUser_Id(Long userId);
    Optional<TomatoSession> findTomatoSessionByUser_IdAndStatus(Long userId, TomatoStatus session);

    Optional<TomatoSession> findFirstByUser_IdAndStatusInOrderByStartTimeDesc(
            Long userId,
            Collection<TomatoStatus> statuses
    );
}

















