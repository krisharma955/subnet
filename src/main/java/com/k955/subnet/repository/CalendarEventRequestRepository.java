package com.k955.subnet.repository;

import com.k955.subnet.entity.CalendarEventRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface CalendarEventRequestRepository extends JpaRepository<CalendarEventRequest, UUID>, JpaSpecificationExecutor<CalendarEventRequest> {

    Page<CalendarEventRequest> findAllByWorkspaceIdAndRequestedById(UUID workspaceId, UUID userId, Pageable pageable);

}
