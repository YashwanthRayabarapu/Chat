package com.RealTime.Chat.repository;

import com.RealTime.Chat.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    Optional<OutboxEvent> findFirstByAggregateIdOrderByIdDesc(UUID aggregateId);
}
