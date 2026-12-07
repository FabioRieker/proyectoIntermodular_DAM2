package com.vulnfollowup.dto;

import java.util.Map;

/**
 * Números del cuadro de mando. pending son los casos sin resolver (ABIERTA o PENDIENTE_DE_REMEDIACION)
 * y overdue los pendientes con la fecha objetivo vencida.
 */
public record DashboardSummary(
        long total,
        long pending,
        long overdue,
        Map<String, Long> bySeverity,
        Map<String, Long> byStatus) {
}
