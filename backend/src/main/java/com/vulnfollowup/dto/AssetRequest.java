package com.vulnfollowup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para dar de alta un activo.
 * Si no se indica ownerEmail, el propietario es el usuario autenticado.
 * providerCode es opcional (activos internos sin proveedor TIC).
 */
public record AssetRequest(
        @NotBlank @Size(max = 40) String code,
        @NotBlank String name,
        @NotBlank String type,
        @NotBlank String environment,
        Boolean active,
        String ownerEmail,
        String providerCode) {
}
