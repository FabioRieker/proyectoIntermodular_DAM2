package com.vulnfollowup.service;

import com.vulnfollowup.dto.ProviderReportResponse;
import com.vulnfollowup.dto.ProviderReportResponse.Assessment;
import com.vulnfollowup.dto.ProviderReportResponse.PendingVulnerability;
import com.vulnfollowup.model.Provider;
import com.vulnfollowup.repository.ProviderPendingVulnerability;
import com.vulnfollowup.repository.ProviderRepository;
import com.vulnfollowup.repository.VulnerabilityRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProviderReportService {
    private final ProviderRepository providers;
    private final VulnerabilityRepository vulnerabilities;

    public ProviderReportService(ProviderRepository providers, VulnerabilityRepository vulnerabilities) {
        this.providers = providers;
        this.vulnerabilities = vulnerabilities;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ProviderReportResponse report(String code) {
        Provider provider = providers.findByCode(code)
            .orElseThrow(() -> new NotFoundException("Proveedor no encontrado: " + code));
        List<ProviderPendingVulnerability> rows = vulnerabilities.findPendingByProviderId(provider.getId());
        boolean atRisk = rows.stream().anyMatch(row -> "CRITICA".equals(row.getSeverity()));
        List<PendingVulnerability> pending = rows.stream().map(ProviderReportService::toPending).toList();
        return new ProviderReportResponse(provider.getCode(), atRisk, pending);
    }

    private static PendingVulnerability toPending(ProviderPendingVulnerability row) {
        Assessment assessment = row.getAssessmentId() == null ? null
            : new Assessment(row.getAssessmentId(), row.getCvssVersion(), row.getVector(),
                row.getAssessedAt(), row.getBaseScore(), row.getSeverity());
        return new PendingVulnerability(row.getIdentifier(), row.getTitle(), row.getStatus(),
            row.getDueDate(), assessment);
    }
}
