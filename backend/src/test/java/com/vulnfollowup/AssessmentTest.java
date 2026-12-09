package com.vulnfollowup;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

// Nueva valoración CVSS sobre una vulnerabilidad que ya existe
@SpringBootTest
@AutoConfigureMockMvc
class AssessmentTest {

    private static final String VECTOR_CRITICO = "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H";
    private static final String VECTOR_BAJO = "CVSS:3.1/AV:N/AC:H/PR:L/UI:R/S:U/C:L/I:L/A:N";

    private final String suffix = UUID.randomUUID().toString().substring(0, 8);
    private final String identifier = "TEST-REVAL-" + suffix;
    private final String assetCode = "TEST-ACT-" + suffix;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void createVulnerability() throws Exception {
        jdbc.update("""
            INSERT INTO assets (code, name, type, owner_id, environment)
            SELECT ?, 'Activo de prueba', 'API', id, 'PRUEBAS' FROM users WHERE email = 'admin@vulnfollowup.local'
            """, assetCode);
        mockMvc.perform(post("/api/vulnerabilities")
                .header(HttpHeaders.AUTHORIZATION, bearer("analyst@vulnfollowup.local", "AnalystSec2026!"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"identifier": "%s", "title": "Prueba de revaloración", "description": "Prueba",
                     "detectedOn": "2026-11-20", "assetCodes": ["%s"],
                     "cvssVersion": "3.1", "cvssVector": "%s", "baseScore": 9.8}
                    """.formatted(identifier, assetCode, VECTOR_CRITICO)))
            .andExpect(status().isCreated());
    }

    @AfterEach
    void deleteTestData() {
        TestData.deleteVulnerabilities(jdbc, identifier);
        jdbc.update("DELETE FROM assets WHERE code = ?", assetCode);
    }

    @Test
    void analystRevaloraYQuedaElHistorial() throws Exception {
        mockMvc.perform(post("/api/vulnerabilities/" + identifier + "/assessments")
                .header(HttpHeaders.AUTHORIZATION, bearer("admin@vulnfollowup.local", "AdminSec2026!"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(VECTOR_BAJO, "3.7")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.assessments.length()").value(2))
            // La más reciente primero
            .andExpect(jsonPath("$.assessments[0].baseScore").value(3.7))
            .andExpect(jsonPath("$.assessments[0].severity").value("BAJA"))
            .andExpect(jsonPath("$.assessments[0].assessorEmail").value("admin@vulnfollowup.local"))
            .andExpect(jsonPath("$.assessments[1].severity").value("CRITICA"));
    }

    @Test
    void viewerNoPuedeRevalorar() throws Exception {
        mockMvc.perform(post("/api/vulnerabilities/" + identifier + "/assessments")
                .header(HttpHeaders.AUTHORIZATION, bearer("viewer@vulnfollowup.local", "ViewerSec2026!"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(VECTOR_BAJO, "3.7")))
            .andExpect(status().isForbidden());
    }

    @Test
    void notaQueNoCoincideDevuelve400() throws Exception {
        mockMvc.perform(post("/api/vulnerabilities/" + identifier + "/assessments")
                .header(HttpHeaders.AUTHORIZATION, bearer("analyst@vulnfollowup.local", "AnalystSec2026!"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(VECTOR_BAJO, "8.0")))
            .andExpect(status().isBadRequest());
    }

    @Test
    void vulnerabilidadInexistenteDevuelve404() throws Exception {
        mockMvc.perform(post("/api/vulnerabilities/NO-EXISTE-" + suffix + "/assessments")
                .header(HttpHeaders.AUTHORIZATION, bearer("analyst@vulnfollowup.local", "AnalystSec2026!"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(VECTOR_BAJO, "3.7")))
            .andExpect(status().isNotFound());
    }

    private static String body(String vector, String score) {
        return """
            {"cvssVersion": "3.1", "cvssVector": "%s", "baseScore": %s}""".formatted(vector, score);
    }

    private String bearer(String email, String password) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(response, "$.token");
    }

}
