package com.vulnfollowup.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ProviderReportResponse(String providerCode, boolean atRisk, List<PendingVulnerability> pending) {
    public record PendingVulnerability(String identifier, String title, String status, LocalDate dueDate,
                                       Assessment assessment) {
    }

    public record Assessment(Long id, String cvssVersion, String vector, Instant assessedAt,
                             BigDecimal baseScore, String severity) {
    }
}
