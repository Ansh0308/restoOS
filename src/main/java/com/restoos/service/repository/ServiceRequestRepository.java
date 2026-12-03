package com.restoos.service.repository;

import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.domain.ServiceRequestStatus;
import com.restoos.service.domain.ServiceRequestType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {

    List<ServiceRequest> findByTableSessionIdOrderByCreatedAtDesc(Long tableSessionId);

    boolean existsByTableSessionIdAndRequestTypeAndStatusInAndCreatedAtAfter(
            Long tableSessionId,
            ServiceRequestType requestType,
            Collection<ServiceRequestStatus> statuses,
            Instant since
    );

    long countByTableSessionIdAndCreatedAtAfter(Long tableSessionId, Instant since);

    List<ServiceRequest> findByStatusInOrderByCreatedAtAsc(Collection<ServiceRequestStatus> statuses);
}
