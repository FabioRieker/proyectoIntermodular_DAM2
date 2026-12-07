package com.vulnfollowup.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vulnfollowup.dto.RemediationRequest;
import com.vulnfollowup.model.RemediationEvent;
import com.vulnfollowup.model.UserAccount;
import com.vulnfollowup.model.Vulnerability;
import com.vulnfollowup.repository.RemediationEventRepository;
import com.vulnfollowup.repository.UserAccountRepository;
import com.vulnfollowup.repository.VulnerabilityRepository;

/**
 * Ciclo de remediación (CU4): estado, responsable, fecha objetivo y evidencias.
 * El caso y su línea del historial se guardan en la misma transacción.
 */
@Service
public class RemediationService {

    // Roles que pueden encargarse de un caso (VIEWER solo consulta)
    public static final List<String> ASSIGNEE_ROLES = List.of("ADMIN", "ANALYST");

    // Estado actual -> estados a los que se puede pasar. CERRADA es el final.
    private static final Map<String, List<String>> TRANSITIONS = Map.of(
        "ABIERTA", List.of("PENDIENTE_DE_REMEDIACION"),
        "PENDIENTE_DE_REMEDIACION", List.of("ABIERTA", "RESUELTA"),
        "RESUELTA", List.of("PENDIENTE_DE_REMEDIACION", "CERRADA"),
        "CERRADA", List.of());

    private final VulnerabilityRepository vulnerabilities;
    private final RemediationEventRepository events;
    private final UserAccountRepository accounts;

    public RemediationService(VulnerabilityRepository vulnerabilities, RemediationEventRepository events,
                              UserAccountRepository accounts) {
        this.vulnerabilities = vulnerabilities;
        this.events = events;
        this.accounts = accounts;
    }

    @Transactional
    public void update(String identifier, RemediationRequest request, String actorEmail) {
        Vulnerability vulnerability = vulnerabilities.findByIdentifier(identifier)
            .orElseThrow(() -> new NotFoundException("Vulnerabilidad no encontrada"));
        UserAccount actor = accounts.findByEmail(actorEmail)
            .orElseThrow(() -> new IllegalArgumentException("No existe la cuenta del autor del cambio"));

        // Control optimista, parte 1: el usuario estaba viendo una versión antigua del caso.
        if (!vulnerability.getVersion().equals(request.version())) {
            throw new ObjectOptimisticLockingFailureException(Vulnerability.class, identifier);
        }

        String previousStatus = vulnerability.getStatus();
        if (previousStatus.equals("CERRADA")) {
            throw new IllegalArgumentException("El caso está CERRADA y ya no se puede modificar");
        }

        List<String> notes = new ArrayList<>();
        if (!isBlank(request.comment())) {
            notes.add(request.comment().strip());
        }
        if (request.assigneeEmail() != null) {
            notes.add(changeAssignee(vulnerability, request.assigneeEmail()));
        }
        if (request.dueDate() != null) {
            vulnerability.changeDueDate(request.dueDate());
            notes.add("Fecha objetivo: " + request.dueDate());
        }
        if (request.status() != null && !request.status().equals(previousStatus)) {
            changeStatus(vulnerability, request);
        }

        boolean statusChanged = !vulnerability.getStatus().equals(previousStatus);
        if (!statusChanged && notes.isEmpty() && isBlank(request.evidence())) {
            throw new IllegalArgumentException("No hay ningún cambio que guardar");
        }

        String comment = notes.isEmpty() ? null : String.join(" | ", notes);
        String evidence = isBlank(request.evidence()) ? null : request.evidence().strip();
        events.save(new RemediationEvent(vulnerability, actor, previousStatus, vulnerability.getStatus(),
            comment, evidence));

        // Control optimista, parte 2: si dos peticiones pasan a la vez la comprobación de arriba,
        // Hibernate hace UPDATE ... WHERE version = ? y la segunda no encuentra la fila: falla y hace rollback.
        vulnerabilities.flush();
    }

    @Transactional(readOnly = true)
    public List<RemediationEvent> history(String identifier) {
        if (vulnerabilities.findByIdentifier(identifier).isEmpty()) {
            throw new NotFoundException("Vulnerabilidad no encontrada");
        }
        return events.findAllByVulnerabilityIdentifierOrderByIdDesc(identifier);
    }

    private void changeStatus(Vulnerability vulnerability, RemediationRequest request) {
        String current = vulnerability.getStatus();
        if (!TRANSITIONS.containsKey(request.status())) {
            throw new IllegalArgumentException("Estado no válido: " + request.status());
        }
        if (!TRANSITIONS.get(current).contains(request.status())) {
            throw new IllegalArgumentException("No se puede pasar de " + current + " a " + request.status());
        }
        if (request.status().equals("RESUELTA") && isBlank(request.evidence())) {
            throw new IllegalArgumentException("Para pasar a RESUELTA hay que indicar una evidencia");
        }
        vulnerability.changeStatus(request.status());
    }

    private String changeAssignee(Vulnerability vulnerability, String email) {
        if (email.isBlank()) {
            vulnerability.assignTo(null);
            return "Sin responsable";
        }
        UserAccount assignee = accounts.findByEmail(email.strip().toLowerCase())
            .filter(user -> user.isEnabled() && ASSIGNEE_ROLES.contains(user.getRole()))
            .orElseThrow(() -> new IllegalArgumentException("El responsable tiene que ser un ADMIN o ANALYST activo"));
        vulnerability.assignTo(assignee);
        return "Responsable: " + assignee.getEmail();
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

}
