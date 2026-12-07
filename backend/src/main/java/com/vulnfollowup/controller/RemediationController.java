package com.vulnfollowup.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.vulnfollowup.dto.AssigneeResponse;
import com.vulnfollowup.dto.RemediationEventResponse;
import com.vulnfollowup.dto.RemediationRequest;
import com.vulnfollowup.dto.VulnerabilityDetail;
import com.vulnfollowup.repository.UserAccountRepository;
import com.vulnfollowup.repository.VulnerabilityRepository;
import com.vulnfollowup.service.RemediationService;

import jakarta.validation.Valid;

// Modificar la remediación: ADMIN y ANALYST. Consultar el historial: cualquier usuario autenticado.
@RestController
public class RemediationController {

    private final RemediationService remediationService;
    private final VulnerabilityRepository vulnerabilities;
    private final UserAccountRepository accounts;

    public RemediationController(RemediationService remediationService, VulnerabilityRepository vulnerabilities,
                                 UserAccountRepository accounts) {
        this.remediationService = remediationService;
        this.vulnerabilities = vulnerabilities;
        this.accounts = accounts;
    }

    // Devuelve el detalle actualizado, con la nueva version
    @PatchMapping("/api/vulnerabilities/{identifier}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    public VulnerabilityDetail update(@PathVariable String identifier, @Valid @RequestBody RemediationRequest body,
                                      Authentication auth) {
        remediationService.update(identifier, body, auth.getName());
        return VulnerabilityDetail.of(vulnerabilities.findByIdentifier(identifier).orElseThrow());
    }

    @GetMapping("/api/vulnerabilities/{identifier}/events")
    public List<RemediationEventResponse> history(@PathVariable String identifier) {
        return remediationService.history(identifier).stream()
            .map(RemediationEventResponse::of)
            .toList();
    }

    // Usuarios a los que se puede asignar un caso (para el desplegable de los clientes)
    @GetMapping("/api/users/assignees")
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    public List<AssigneeResponse> assignees() {
        return accounts.findAllByEnabledTrueAndRoleInOrderByEmailAsc(RemediationService.ASSIGNEE_ROLES).stream()
            .map(user -> new AssigneeResponse(user.getId(), user.getEmail(), user.getRole()))
            .toList();
    }

}
