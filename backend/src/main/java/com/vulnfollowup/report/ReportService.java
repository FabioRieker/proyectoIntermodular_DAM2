package com.vulnfollowup.report;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;

/**
 * Informe de vulnerabilidades pendientes. Se genera en segundo plano:
 * un hilo consulta la base de datos y un proceso hijo escribe el CSV y el HTML.
 */
@Service
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);
    private static final long TIMEOUT_SECONDS = 30;

    private static final String HEADER =
        "Identificador\tTítulo\tSeveridad\tCVSS\tEstado\tResponsable\tFecha objetivo\tActivos";

    private static final String PENDING_SQL = """
        SELECT v.identifier, v.title, c.severity, c.base_score, v.status, u.email, v.due_date,
               (SELECT string_agg(a.code, ', ' ORDER BY a.code)
                FROM vulnerability_assets va JOIN assets a ON a.id = va.asset_id
                WHERE va.vulnerability_id = v.id) AS assets
        FROM vulnerabilities v
        LEFT JOIN users u ON u.id = v.assignee_id
        LEFT JOIN LATERAL (
            SELECT base_score, severity FROM cvss_assessments
            WHERE vulnerability_id = v.id
            ORDER BY assessed_at DESC, id DESC
            LIMIT 1
        ) c ON true
        WHERE v.status IN ('ABIERTA', 'PENDIENTE_DE_REMEDIACION')
        ORDER BY c.base_score DESC NULLS LAST, v.id
        """;

    private final JdbcTemplate jdbc;
    private final ReportRunner runner = new ReportRunner(ReportRunner.defaultCommand(), TIMEOUT_SECONDS);

    // Dos informes como máximo a la vez; el resto espera en la cola
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final Map<UUID, ReportJob> jobs = new ConcurrentHashMap<>();

    public ReportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public ReportJob start(String requestedBy) {
        ReportJob job = new ReportJob(requestedBy);
        jobs.put(job.getId(), job);
        executor.submit(() -> generate(job));
        return job;
    }

    public ReportJob find(UUID id) {
        return jobs.get(id);
    }

    private void generate(ReportJob job) {
        log.info("Informe {} empezado", job.getId());
        try {
            // Cada informe usa su propia carpeta temporal, así dos a la vez no se pisan los ficheros
            Path folder = Files.createTempDirectory("informe-");
            Path data = folder.resolve("datos.tsv");
            Path csv = folder.resolve("informe.csv");
            Path html = folder.resolve("informe.html");
            try {
                Files.write(data, pendingLines());
                runner.run(data, csv, html);
                job.complete(Files.readString(csv), Files.readString(html));
                log.info("Informe {} completado", job.getId());
            } finally {
                Files.deleteIfExists(data);
                Files.deleteIfExists(csv);
                Files.deleteIfExists(html);
                Files.deleteIfExists(folder);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            job.fail("Informe interrumpido");
        } catch (IOException e) {
            log.error("Informe {} fallido: {}", job.getId(), e.getMessage());
            job.fail(e.getMessage());
        } catch (RuntimeException e) {
            // El detalle (por ejemplo, un error de SQL) se queda en el log, no se enseña al usuario
            log.error("Informe {} fallido", job.getId(), e);
            job.fail("No se pudieron leer los datos del informe");
        }
    }

    private List<String> pendingLines() {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        jdbc.query(PENDING_SQL, row -> {
            List<String> fields = new ArrayList<>();
            for (int i = 1; i <= 8; i++) {
                String value = row.getString(i);
                // Un tabulador o salto de línea dentro de un título rompería el formato
                fields.add(value == null ? "" : value.replaceAll("\\s+", " "));
            }
            lines.add(String.join("\t", fields));
        });
        return lines;
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

}
