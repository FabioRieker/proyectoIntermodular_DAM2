package com.vulnfollowup.scan;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Un análisis lanzado por un usuario.
 * Lo modifica el hilo del ExecutorService y lo leen los hilos de las peticiones HTTP,
 * por eso los métodos son synchronized.
 */
public class ScanJob {

    private final UUID id = UUID.randomUUID();
    private final String requestedBy;
    private final String assetCode;
    private final Instant createdAt = Instant.now();

    private ScanStatus status = ScanStatus.EN_CURSO;
    private Instant finishedAt;
    private Map<String, Integer> summary;
    private List<Finding> findings;
    private int saved;
    private String error;

    // assetCode es null si los hallazgos no se guardan en la base de datos
    public ScanJob(String requestedBy, String assetCode) {
        this.requestedBy = requestedBy;
        this.assetCode = assetCode;
    }

    public synchronized void complete(Map<String, Integer> summary, List<Finding> findings, int saved) {
        this.saved = saved;
        this.summary = summary;
        this.findings = List.copyOf(findings);
        this.status = ScanStatus.COMPLETADO;
        this.finishedAt = Instant.now();
    }

    public synchronized void fail(String error) {
        this.error = error;
        this.status = ScanStatus.FALLIDO;
        this.finishedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getRequestedBy() {
        return requestedBy;
    }

    public String getAssetCode() {
        return assetCode;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public synchronized ScanStatus getStatus() {
        return status;
    }

    public synchronized Instant getFinishedAt() {
        return finishedAt;
    }

    public synchronized Map<String, Integer> getSummary() {
        return summary;
    }

    public synchronized List<Finding> getFindings() {
        return findings;
    }

    // Vulnerabilidades creadas o enlazadas con el activo
    public synchronized int getSaved() {
        return saved;
    }

    public synchronized String getError() {
        return error;
    }

}
