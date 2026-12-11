package com.vulnfollowup.dao;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * DAO con JDBC para los totales del cuadro de mando.
 * Se usa SQL directo porque son agregaciones (GROUP BY, DISTINCT ON) que con JPA obligarían
 * a traer todos los casos a memoria.
 */
@Repository
public class DashboardDao {

    private final JdbcTemplate jdbc;

    public DashboardDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // La severidad de un caso es la de su última valoración CVSS
    public Map<String, Long> countBySeverity(List<String> severities) {
        return count(severities, """
            SELECT severity, count(*) FROM (
                SELECT DISTINCT ON (vulnerability_id) severity
                FROM cvss_assessments
                ORDER BY vulnerability_id, assessed_at DESC, id DESC
            ) latest GROUP BY severity""");
    }

    public Map<String, Long> countByStatus(List<String> statuses) {
        return count(statuses, "SELECT status, count(*) FROM vulnerabilities GROUP BY status");
    }

    // Casos sin resolver cuya fecha objetivo ya ha pasado
    public long countOverdue() {
        Long overdue = jdbc.queryForObject("""
            SELECT count(*) FROM vulnerabilities
            WHERE status IN ('ABIERTA', 'PENDIENTE_DE_REMEDIACION') AND due_date < CURRENT_DATE""", Long.class);
        return overdue;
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
