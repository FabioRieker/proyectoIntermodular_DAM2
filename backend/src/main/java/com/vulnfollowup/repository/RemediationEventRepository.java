package com.vulnfollowup.repository;

import com.vulnfollowup.model.RemediationEvent;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RemediationEventRepository extends JpaRepository<RemediationEvent, Long> {
    // Del más reciente al más antiguo
    @EntityGraph(attributePaths = "actor")
    List<RemediationEvent> findAllByVulnerabilityIdentifierOrderByIdDesc(String identifier);
}
