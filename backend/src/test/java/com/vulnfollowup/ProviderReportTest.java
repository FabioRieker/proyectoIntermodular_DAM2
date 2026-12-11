package com.vulnfollowup;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vulnfollowup.security.JwtService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProviderReportTest {
    private static final OffsetDateTime ASSESSED_AT = OffsetDateTime.parse("2026-11-02T10:00:00Z");
    private static final String CRITICAL_VECTOR = "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H";
    private static final String MEDIUM_VECTOR = "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:N/A:N";
    private static final String VIEWER_EMAIL = "viewer@vulnfollowup.local";

    private final String suffix = UUID.randomUUID().toString().substring(0, 12);
    private final String providerCode = "PRV-REPORT-" + suffix;
    private long analystId;
    private long firstAsset;
    private long secondAsset;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private JwtService jwt;

    @BeforeEach
    void preparaProveedorYActivos() {
        analystId = jdbc.queryForObject("SELECT id FROM users WHERE email = 'analyst@vulnfollowup.local'", Long.class);
        Long providerId = jdbc.queryForObject("""
            INSERT INTO providers (code, name, service, criticality, contract_ref, review_date, contact)
            VALUES (?, 'Proveedor de prueba', 'Hosting', 'BAJA', 'PRUEBA', DATE '2020-01-31', 'soporte@prueba.example')
            RETURNING id
            """, Long.class, providerCode);
        firstAsset = asset("A1", providerId);
        secondAsset = asset("A2", providerId);
    }

    @Test
    void viewerVeUnUnicoCasoCriticoConFechaYUnCasoSinValoracion() throws Exception {
        long critical = vulnerability("CRITICO", "PENDIENTE_DE_REMEDIACION", LocalDate.of(2026, 12, 31));
        link(critical, firstAsset);
        link(critical, secondAsset);
        assess(critical, MEDIUM_VECTOR, "5.3", ASSESSED_AT);
        long latest = assess(critical, CRITICAL_VECTOR, "9.8", ASSESSED_AT);

        link(vulnerability("SIN-VALORACION", "ABIERTA", null), firstAsset);
        long unrelated = vulnerability("SIN-PROVEEDOR", "ABIERTA", null);
        link(unrelated, asset("INTERNO", null));
        assess(unrelated, CRITICAL_VECTOR, "9.8", ASSESSED_AT);

        report(providerCode)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.providerCode").value(providerCode))
            .andExpect(jsonPath("$.atRisk").value(true))
            .andExpect(jsonPath("$.pending.length()").value(2))
            .andExpect(jsonPath("$.pending[0].identifier").value("CRITICO-" + suffix))
            .andExpect(jsonPath("$.pending[0].status").value("PENDIENTE_DE_REMEDIACION"))
            .andExpect(jsonPath("$.pending[0].dueDate").value("2026-12-31"))
            .andExpect(jsonPath("$.pending[0].assessment.id").value(latest))
            .andExpect(jsonPath("$.pending[0].assessment.cvssVersion").value("3.1"))
            .andExpect(jsonPath("$.pending[0].assessment.vector").value(CRITICAL_VECTOR))
            .andExpect(jsonPath("$.pending[0].assessment.assessedAt").value("2026-11-02T10:00:00Z"))
            .andExpect(jsonPath("$.pending[0].assessment.baseScore").value(9.8))
            .andExpect(jsonPath("$.pending[0].assessment.severity").value("CRITICA"))
            .andExpect(jsonPath("$.pending[1].identifier").value("SIN-VALORACION-" + suffix))
            .andExpect(jsonPath("$.pending[1].dueDate").value(nullValue()))
            .andExpect(jsonPath("$.pending[1].assessment").value(nullValue()));
    }

    @Test
    void unaCriticaAntiguaODeUnCasoCerradoNoMarcaRiesgo() throws Exception {
        long downgraded = vulnerability("REEVALUADO", "ABIERTA", null);
        link(downgraded, firstAsset);
        assess(downgraded, MEDIUM_VECTOR, "5.3", ASSESSED_AT);
        assess(downgraded, CRITICAL_VECTOR, "9.8", ASSESSED_AT.minusDays(1));
        long closed = vulnerability("CERRADO", "CERRADA", null);
        link(closed, firstAsset);
        assess(closed, CRITICAL_VECTOR, "9.8", ASSESSED_AT);

        report(providerCode)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.atRisk").value(false))
            .andExpect(jsonPath("$.pending.length()").value(1))
            .andExpect(jsonPath("$.pending[0].identifier").value("REEVALUADO-" + suffix))
            .andExpect(jsonPath("$.pending[0].assessment.severity").value("MEDIA"))
            .andExpect(jsonPath("$.pending[0].assessment.baseScore").value(5.3));
    }

    @Test
    void proveedorConocidoSinPendientesDevuelveUnInformeVacio() throws Exception {
        long resolved = vulnerability("RESUELTO", "RESUELTA", null);
        link(resolved, firstAsset);
        assess(resolved, CRITICAL_VECTOR, "9.8", ASSESSED_AT);

        report(providerCode)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.providerCode").value(providerCode))
            .andExpect(jsonPath("$.atRisk").value(false))
            .andExpect(jsonPath("$.pending").isEmpty());
    }

    @Test
    void proveedorDesconocidoDevuelve404YLaRutaRequiereAutenticacion() throws Exception {
        String missingCode = "PRV-AUSENTE-" + suffix;
        report(missingCode)
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Proveedor no encontrado: " + missingCode))
            .andExpect(jsonPath("$.path").value("/api/providers/" + missingCode + "/report"));
        mockMvc.perform(get("/api/providers/{code}/report", providerCode)).andExpect(status().isUnauthorized());
    }

    private ResultActions report(String code) throws Exception {
        return mockMvc.perform(get("/api/providers/{code}/report", code)
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.generateToken(VIEWER_EMAIL, "VIEWER")));
    }

    private long asset(String name, Long providerId) {
        return jdbc.queryForObject("""
            INSERT INTO assets (code, name, type, owner_id, environment, provider_id)
            VALUES (?, ?, 'API', ?, 'PRUEBAS', ?) RETURNING id
            """, Long.class, name + "-" + suffix, name, analystId, providerId);
    }

    private long vulnerability(String name, String status, LocalDate dueDate) {
        return jdbc.queryForObject("""
            INSERT INTO vulnerabilities (identifier, title, description, detected_on, status, due_date)
            VALUES (?, ?, 'Prueba del informe', DATE '2026-11-01', ?, ?) RETURNING id
            """, Long.class, name + "-" + suffix, name, status, dueDate);
    }

    private void link(long vulnerabilityId, long assetId) {
        jdbc.update("INSERT INTO vulnerability_assets (vulnerability_id, asset_id) VALUES (?, ?)",
            vulnerabilityId, assetId);
    }

    private long assess(long vulnerabilityId, String vector, String score, OffsetDateTime assessedAt) {
        return jdbc.queryForObject("""
            INSERT INTO cvss_assessments (vulnerability_id, assessor_id, cvss_version, vector, base_score, assessed_at)
            VALUES (?, ?, '3.1', ?, ?, ?) RETURNING id
            """, Long.class, vulnerabilityId, analystId, vector, new BigDecimal(score), assessedAt);
    }
}
