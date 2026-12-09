package com.vulnfollowup.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.vulnfollowup.dao.DashboardDao;
import com.vulnfollowup.dto.DashboardSummary;

/** Totales del cuadro de mando. Las consultas están en DashboardDao; aquí se calculan los totales. */
@Service
public class DashboardService {

    private static final List<String> SEVERITIES = List.of("CRITICA", "ALTA", "MEDIA", "BAJA", "NINGUNA");
    private static final List<String> STATUSES =
        List.of("ABIERTA", "PENDIENTE_DE_REMEDIACION", "RESUELTA", "CERRADA");

    private final DashboardDao dashboardDao;

    public DashboardService(DashboardDao dashboardDao) {
        this.dashboardDao = dashboardDao;
    }

    // REPEATABLE_READ: las tres consultas ven los mismos datos aunque otro usuario guarde a la vez
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DashboardSummary summary() {
        Map<String, Long> bySeverity = dashboardDao.countBySeverity(SEVERITIES);
        Map<String, Long> byStatus = dashboardDao.countByStatus(STATUSES);

        long total = 0;
        for (long amount : byStatus.values()) {
            total += amount;
        }
        long pending = byStatus.get("ABIERTA") + byStatus.get("PENDIENTE_DE_REMEDIACION");
        long overdue = dashboardDao.countOverdue();
        return new DashboardSummary(total, pending, overdue, bySeverity, byStatus);
    }

}
