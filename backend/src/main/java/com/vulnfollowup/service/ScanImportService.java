package com.vulnfollowup.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vulnfollowup.model.Asset;
import com.vulnfollowup.model.Vulnerability;
import com.vulnfollowup.nvd.NvdCve;
import com.vulnfollowup.repository.AssetRepository;
import com.vulnfollowup.repository.VulnerabilityRepository;
import com.vulnfollowup.scan.Finding;
import com.vulnfollowup.service.VulnerabilityRegistrationService.InitialAssessment;
import com.vulnfollowup.service.VulnerabilityRegistrationService.Registration;

/** Guarda como vulnerabilidades los CVE que encuentra el escáner. */
@Service
public class ScanImportService {

    private final VulnerabilityRegistrationService registrationService;
    private final VulnerabilityRepository vulnerabilities;
    private final AssetRepository assets;

    public ScanImportService(VulnerabilityRegistrationService registrationService,
                             VulnerabilityRepository vulnerabilities, AssetRepository assets) {
        this.registrationService = registrationService;
        this.vulnerabilities = vulnerabilities;
        this.assets = assets;
    }

    public void checkAsset(String assetCode) {
        if (assets.findAllByCodeIn(List.of(assetCode)).isEmpty()) {
            throw new IllegalArgumentException("Activos inexistentes: " + assetCode);
        }
    }

    /**
     * Cada hallazgo va en su propia transacción: si uno falla, los demás se guardan igual.
     * Si el CVE ya existe solo se enlaza con el activo, así repetir un análisis no duplica nada.
     * Devuelve true si se ha creado o enlazado, y false si no había nada que guardar.
     */
    @Transactional
    public boolean save(Finding finding, String assetCode, String userEmail) {
        Optional<Vulnerability> existing = vulnerabilities.findByIdentifier(finding.id());
        if (existing.isPresent()) {
            Asset asset = assets.findAllByCodeIn(List.of(assetCode)).getFirst();
            return existing.get().addAsset(asset);
        }

        // Sin nota oficial CVSS 3.1 no se puede registrar (el validador solo admite esa versión)
        NvdCve nvd = finding.nvd();
        if (nvd == null || nvd.cvssScore() == null || !"3.1".equals(nvd.cvssVersion())) {
            return false;
        }
        String title = finding.packageName() + " " + finding.installedVersion() + ": " + finding.id();
        registrationService.register(new Registration(finding.id(), title, nvd.description(), LocalDate.now(),
            Set.of(assetCode), new InitialAssessment(userEmail, nvd.cvssVersion(), nvd.cvssVector(),
                BigDecimal.valueOf(nvd.cvssScore()))));
        return true;
    }

}
