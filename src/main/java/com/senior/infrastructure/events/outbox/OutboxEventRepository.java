package com.senior.infrastructure.events.outbox;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from OutboxEvent e where e.eventId = :id")
    Optional<OutboxEvent> findByIdForUpdate(@Param("id") String id);

    @Query("select e.eventId from OutboxEvent e where e.state in :states and e.nextAttemptAt <= :now "
            + "order by e.occurredAt, e.eventId")
    List<String> findEligible(@Param("states") List<OutboxEvent.State> states,
                              @Param("now") Instant now, Pageable page);
}
