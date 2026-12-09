package com.vulnfollowup.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vulnfollowup.cvss.Cvss31Validator;
import com.vulnfollowup.dto.AssessmentRequest;
import com.vulnfollowup.model.UserAccount;
import com.vulnfollowup.model.Vulnerability;
import com.vulnfollowup.repository.UserAccountRepository;
import com.vulnfollowup.repository.VulnerabilityRepository;

/**
 * Añade una nueva valoración CVSS a una vulnerabilidad (por ejemplo, cuando cambia el entorno
 * o aparece un exploit). Las valoraciones anteriores se conservan como historial.
 */
@Service
public class AssessmentService {

    private final VulnerabilityRepository vulnerabilities;
    private final UserAccountRepository accounts;
    private final Cvss31Validator cvssValidator = new Cvss31Validator();

    public AssessmentService(VulnerabilityRepository vulnerabilities, UserAccountRepository accounts) {
        this.vulnerabilities = vulnerabilities;
        this.accounts = accounts;
    }

    @Transactional
    public void addAssessment(String identifier, AssessmentRequest request, String assessorEmail) {
        Vulnerability vulnerability = vulnerabilities.findByIdentifier(identifier)
            .orElseThrow(() -> new NotFoundException("Vulnerabilidad no encontrada: " + identifier));

        if ("CERRADA".equals(vulnerability.getStatus())) {
            throw new IllegalArgumentException("El caso está CERRADA y ya no se puede valorar de nuevo");
        }

        // Comprueba el vector y que la nota coincide con la calculada
        cvssValidator.validate(request.cvssVersion(), request.cvssVector(), request.baseScore());

        UserAccount assessor = accounts.findByEmail(assessorEmail)
            .orElseThrow(() -> new IllegalArgumentException("No existe la cuenta del evaluador"));

        // La vulnerabilidad ya está cargada en la transacción: al terminar, JPA guarda la nueva
        // valoración (cascade PERSIST). No se llama a save() porque haría un merge y la perdería.
        vulnerability.addAssessment(assessor, request.cvssVersion(), request.cvssVector(), request.baseScore());
    }
}
