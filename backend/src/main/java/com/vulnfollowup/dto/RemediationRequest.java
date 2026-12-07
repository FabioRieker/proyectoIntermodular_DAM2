package com.vulnfollowup.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

/**
 * Cambios en la remediación de un caso. Lo que venga a null no se modifica.
 * Con assigneeEmail vacío ("") se quita el responsable.
 * version es la que devolvió el detalle: si ya no coincide, otro usuario ha cambiado el caso.
 */
public record RemediationRequest(
        @NotNull Long version,
        String status,
        String assigneeEmail,
        LocalDate dueDate,
        String comment,
        String evidence) {
}
