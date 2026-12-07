package com.vulnfollowup.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.vulnfollowup.dto.DashboardSummary;

/** Totales del cuadro de mando. Se cuentan en PostgreSQL para no traer todos los casos a memoria. */
@Service
public class DashboardService {

    private static final List<String> SEVERITIES = List.of("CRITICA", "ALTA", "MEDIA", "BAJA", "NINGUNA");
    private static final List<String> STATUSES =
        List.of("ABIERTA", "PENDIENTE_DE_REMEDIACION", "RESUELTA", "CERRADA");

    private final JdbcTemplate jdbc;

    public DashboardService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // REPEATABLE_READ: las tres consultas ven los mismos datos aunque otro usuario guarde a la vez
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DashboardSummary summary() {
        // La severidad de un caso es la de su última valoración CVSS
        Map<String, Long> bySeverity = count(SEVERITIES, """
            SELECT severity, count(*) FROM (
                SELECT DISTINCT ON (vulnerability_id) severity
                FROM cvss_assessments
                ORDER BY vulnerability_id, assessed_at DESC, id DESC
            ) latest GROUP BY severity""");
        Map<String, Long> byStatus = count(STATUSES, "SELECT status, count(*) FROM vulnerabilities GROUP BY status");

        long total = 0;
        for (long amount : byStatus.values()) {
            total += amount;
        }
        long pending = byStatus.get("ABIERTA") + byStatus.get("PENDIENTE_DE_REMEDIACION");
        Long overdue = jdbc.queryForObject("""
            SELECT count(*) FROM vulnerabilities
            WHERE status IN ('ABIERTA', 'PENDIENTE_DE_REMEDIACION') AND due_date < CURRENT_DATE""", Long.class);
        return new DashboardSummary(total, pending, overdue, bySeverity, byStatus);
    }

    // Empieza con todos los valores a 0 para que los gráficos siempre reciban todas las categorías
    private Map<String, Long> count(List<String> keys, String sql) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String key : keys) {
            counts.put(key, 0L);
        }
        jdbc.query(sql, row -> {
            counts.put(row.getString(1), row.getLong(2));
        });
        return counts;
    }

}
