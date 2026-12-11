package com.vulnfollowup.controller;

import java.net.URI;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vulnfollowup.dto.AssetRequest;
import com.vulnfollowup.dto.AssetResponse;
import com.vulnfollowup.dto.ProviderReportResponse;
import com.vulnfollowup.dto.ProviderRequest;
import com.vulnfollowup.dto.ProviderResponse;
import com.vulnfollowup.repository.AssetRepository;
import com.vulnfollowup.repository.ProviderRepository;
import com.vulnfollowup.service.CatalogManagementService;
import com.vulnfollowup.service.ProviderReportService;

import jakarta.validation.Valid;

/**
 * Catálogo de activos y proveedores TIC.
 * Consultar: cualquier usuario autenticado.
 * Alta de activos: ADMIN y ANALYST.
 * Gestión de proveedores (alta y baja): solo ADMIN.
 */
@RestController
public class CatalogController {

    private final AssetRepository assets;
    private final ProviderRepository providers;
    private final CatalogManagementService management;
    private final ProviderReportService reports;

    public CatalogController(AssetRepository assets, ProviderRepository providers,
                             CatalogManagementService management, ProviderReportService reports) {
        this.assets = assets;
        this.providers = providers;
        this.management = management;
        this.reports = reports;
    }

    /**
     * Listado de activos con filtros opcionales.
     * Ejemplo: /api/assets?type=API&environment=PRODUCCION&active=true&providerCode=PRV-NUBE
     */
    @GetMapping("/api/assets")
    public List<AssetResponse> listAssets(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String environment,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String providerCode) {
        return assets.findAllByOrderByCodeAsc().stream()
            .map(AssetResponse::of)
            .filter(a -> type == null || type.equalsIgnoreCase(a.type()))
            .filter(a -> environment == null || environment.equalsIgnoreCase(a.environment()))
            .filter(a -> active == null || active == a.active())
            .filter(a -> providerCode == null || providerCode.equals(a.providerCode()))
            .toList();
    }

    @PostMapping("/api/assets")
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    public ResponseEntity<AssetResponse> createAsset(@Valid @RequestBody AssetRequest body, Authentication auth) {
        AssetResponse created = AssetResponse.of(management.createAsset(body, auth.getName()));
        return ResponseEntity.created(URI.create("/api/assets/" + created.code())).body(created);
    }

    @GetMapping("/api/providers")
    public List<ProviderResponse> listProviders() {
        return providers.findAll(Sort.by("code")).stream()
            .map(ProviderResponse::of)
            .toList();
    }

    @GetMapping("/api/providers/{code}/report")
    public ProviderReportResponse providerReport(@PathVariable String code) {
        return reports.report(code);
    }

    @PostMapping("/api/providers")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProviderResponse> createProvider(@Valid @RequestBody ProviderRequest body) {
        ProviderResponse created = ProviderResponse.of(management.createProvider(body));
        return ResponseEntity.created(URI.create("/api/providers/" + created.code())).body(created);
    }

    @DeleteMapping("/api/providers/{code}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteProvider(@PathVariable String code) {
        management.deleteProvider(code);
        return ResponseEntity.noContent().build();
    }

}
