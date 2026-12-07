package com.vulnfollowup.controller;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vulnfollowup.report.ReportJob;
import com.vulnfollowup.report.ReportService;
import com.vulnfollowup.report.ReportStatus;
import com.vulnfollowup.security.SecurityErrorResponse;

import jakarta.servlet.http.HttpServletRequest;

// Generar informes: ADMIN y ANALYST. Consultarlos y descargarlos: cualquier usuario autenticado.
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    public ResponseEntity<ReportJob> start(Authentication auth) {
        ReportJob job = reportService.start(auth.getName());
        return ResponseEntity.accepted()
            .location(URI.create("/api/reports/" + job.getId()))
            .body(job);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> find(@PathVariable UUID id, HttpServletRequest request) {
        ReportJob job = reportService.find(id);
        if (job == null) {
            return notFound(request);
        }
        return ResponseEntity.ok(job);
    }

    @GetMapping("/{id}/csv")
    public ResponseEntity<?> csv(@PathVariable UUID id, HttpServletRequest request) {
        ReportJob job = reportService.find(id);
        if (job == null || job.getStatus() != ReportStatus.COMPLETADO) {
            return notFound(request);
        }
        return file(job.getCsv(), "text/csv;charset=UTF-8", "vulnerabilidades-pendientes.csv");
    }

    @GetMapping("/{id}/html")
    public ResponseEntity<?> html(@PathVariable UUID id, HttpServletRequest request) {
        ReportJob job = reportService.find(id);
        if (job == null || job.getStatus() != ReportStatus.COMPLETADO) {
            return notFound(request);
        }
        return file(job.getHtml(), "text/html;charset=UTF-8", "vulnerabilidades-pendientes.html");
    }

    private static ResponseEntity<String> file(String content, String type, String name) {
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_TYPE, type)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
            .body(content);
    }

    private static ResponseEntity<?> notFound(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(SecurityErrorResponse.body(HttpStatus.NOT_FOUND, "Informe no encontrado o sin terminar",
                request.getRequestURI()));
    }

}
