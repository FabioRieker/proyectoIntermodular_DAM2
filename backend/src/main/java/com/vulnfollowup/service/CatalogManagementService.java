package com.vulnfollowup.service;

import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vulnfollowup.dto.AssetRequest;
import com.vulnfollowup.dto.ProviderRequest;
import com.vulnfollowup.model.Asset;
import com.vulnfollowup.model.Provider;
import com.vulnfollowup.model.UserAccount;
import com.vulnfollowup.repository.AssetRepository;
import com.vulnfollowup.repository.ProviderRepository;
import com.vulnfollowup.repository.UserAccountRepository;

/**
 * Alta de activos y gestión de proveedores TIC desde la API.
 * Usa los repositorios que ya existen; las restricciones de rol están en el controlador.
 */
@Service
public class CatalogManagementService {

    private final AssetRepository assets;
    private final ProviderRepository providers;
    private final UserAccountRepository accounts;

    public CatalogManagementService(AssetRepository assets, ProviderRepository providers,
                                    UserAccountRepository accounts) {
        this.assets = assets;
        this.providers = providers;
        this.accounts = accounts;
    }

    @Transactional
    public Asset createAsset(AssetRequest request, String currentUserEmail) {
        if (!assets.findAllByCodeIn(Set.of(request.code())).isEmpty()) {
            throw new DuplicateException("Ya existe un activo con el código " + request.code());
        }

        // Si no viene propietario, el activo es del usuario que lo crea
        String ownerEmail = request.ownerEmail() == null || request.ownerEmail().isBlank()
            ? currentUserEmail : request.ownerEmail();
        UserAccount owner = accounts.findByEmail(ownerEmail)
            .orElseThrow(() -> new IllegalArgumentException("No existe el usuario propietario " + ownerEmail));

        Provider provider = null;
        if (request.providerCode() != null && !request.providerCode().isBlank()) {
            provider = providers.findByCode(request.providerCode())
                .orElseThrow(() -> new IllegalArgumentException("No existe el proveedor " + request.providerCode()));
        }

        boolean active = request.active() == null || request.active();
        Asset asset = new Asset(request.code(), request.name(), request.type(), owner,
            request.environment(), active, provider);
        return assets.save(asset);
    }

    @Transactional
    public Provider createProvider(ProviderRequest request) {
        if (providers.findByCode(request.code()).isPresent()) {
            throw new DuplicateException("Ya existe un proveedor con el código " + request.code());
        }
        Provider provider = new Provider(request.code(), request.name(), request.service(),
            request.criticality(), request.contractRef(), request.reviewDate(), request.contact());
        return providers.save(provider);
    }

    @Transactional
    public void deleteProvider(String code) {
        Provider provider = providers.findByCode(code)
            .orElseThrow(() -> new NotFoundException("Proveedor no encontrado: " + code));
        boolean inUse = assets.findAllByOrderByCodeAsc().stream()
            .anyMatch(a -> a.getProvider() != null && code.equals(a.getProvider().getCode()));
        if (inUse) {
            throw new DuplicateException("No se puede borrar el proveedor " + code + " porque tiene activos asociados");
        }
        providers.delete(provider);
    }
}
