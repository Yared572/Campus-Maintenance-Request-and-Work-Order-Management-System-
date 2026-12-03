package com.dbu.maintenance.server.persistence;

import com.dbu.maintenance.domain.enums.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface HistoryRepository
        extends JpaRepository<HistoryEntity, Long> {

    List<HistoryEntity> findByRequestIdOrderByCreatedAtAsc(Long id);

    List<HistoryEntity> findByRequestIdInAndStatusOrderByCreatedAtDesc(
            Collection<Long> requestIds,
            RequestStatus status
    );
}
