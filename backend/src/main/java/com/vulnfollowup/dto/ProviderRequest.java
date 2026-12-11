package com.vulnfollowup.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Datos para dar de alta un proveedor TIC. Solo puede hacerlo un ADMIN.
public record ProviderRequest(
        @NotBlank @Size(max = 40) String code,
        @NotBlank String name,
        @NotBlank String service,
        @NotNull @Pattern(regexp = "BAJA|MEDIA|ALTA", message = "debe ser BAJA, MEDIA o ALTA") String criticality,
        @NotBlank String contractRef,
        @NotNull LocalDate reviewDate,
        @NotBlank String contact) {
}
