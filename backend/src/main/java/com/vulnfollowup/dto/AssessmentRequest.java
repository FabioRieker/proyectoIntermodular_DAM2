package com.vulnfollowup.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Nueva valoración CVSS de una vulnerabilidad que ya existe.
 * El evaluador es el usuario autenticado.
 */
public record AssessmentRequest(
        @NotBlank String cvssVersion,
        @NotBlank String cvssVector,
        @NotNull BigDecimal baseScore) {
}
