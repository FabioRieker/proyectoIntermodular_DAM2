package com.vulnfollowup.report;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Un informe pedido por un usuario. Lo modifica el hilo del ExecutorService y lo leen
 * los hilos de las peticiones HTTP, por eso los métodos son synchronized (igual que en ScanJob).
 */
public class ReportJob {

    private final UUID id = UUID.randomUUID();
    private final String requestedBy;
    private final Instant createdAt = Instant.now();

    private ReportStatus status = ReportStatus.EN_CURSO;
    private Instant finishedAt;
    private String error;
    private String csv;
    private String html;

    public ReportJob(String requestedBy) {
        this.requestedBy = requestedBy;
    }

    public synchronized void complete(String csv, String html) {
        this.csv = csv;
        this.html = html;
        this.status = ReportStatus.COMPLETADO;
        this.finishedAt = Instant.now();
    }

    public synchronized void fail(String error) {
        this.error = error;
        this.status = ReportStatus.FALLIDO;
        this.finishedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getRequestedBy() {
        return requestedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public synchronized ReportStatus getStatus() {
        return status;
    }

    public synchronized Instant getFinishedAt() {
        return finishedAt;
    }

    public synchronized String getError() {
        return error;
    }

    // El contenido se descarga aparte, no va en el JSON del estado
    @JsonIgnore
    public synchronized String getCsv() {
        return csv;
    }

    @JsonIgnore
    public synchronized String getHtml() {
        return html;
    }

}
