package com.vulnfollowup;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class RemediationControllerTest {

    private final String identifier = "TEST-REM-" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;

    private String analyst;

    @BeforeEach
    void createVulnerability() throws Exception {
        jdbc.update("""
            INSERT INTO vulnerabilities (identifier, title, description, detected_on)
            VALUES (?, 'Caso de prueba', 'Prueba de remediación', CURRENT_DATE)
            """, identifier);
        analyst = bearer("analyst@vulnfollowup.local", "AnalystSec2026!");
    }

    @AfterEach
    void deleteTestData() {
        TestData.deleteVulnerabilities(jdbc, identifier);
    }

    @Test
    void cicloCompletoHastaCerrada() throws Exception {
        change(analyst, """
            {"version": 0, "status": "PENDIENTE_DE_REMEDIACION", "dueDate": "2027-01-15",
             "assigneeEmail": "analyst@vulnfollowup.local", "comment": "Se planifica el parche"}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PENDIENTE_DE_REMEDIACION"))
            .andExpect(jsonPath("$.assigneeEmail").value("analyst@vulnfollowup.local"))
            .andExpect(jsonPath("$.dueDate").value("2027-01-15"))
            .andExpect(jsonPath("$.version").value(1));
        change(analyst, "{\"version\": 1, \"status\": \"RESUELTA\", \"evidence\": \"Actualizado a la 2.17.1\"}")
            .andExpect(status().isOk());
        change(analyst, "{\"version\": 2, \"status\": \"CERRADA\"}")
            .andExpect(status().isOk());

        // El historial lo puede ver también un VIEWER
        mockMvc.perform(get("/api/vulnerabilities/" + identifier + "/events")
                .header(HttpHeaders.AUTHORIZATION, bearer("viewer@vulnfollowup.local", "ViewerSec2026!")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].newStatus").value("CERRADA"))
            .andExpect(jsonPath("$[1].evidence").value("Actualizado a la 2.17.1"))
            .andExpect(jsonPath("$[2].actorEmail").value("analyst@vulnfollowup.local"));

        // Un caso cerrado ya no se modifica
        change(analyst, "{\"version\": 3, \"comment\": \"otro\"}").andExpect(status().isBadRequest());
    }

    @Test
    void viewerNoPuedeCambiarElEstado() throws Exception {
        change(bearer("viewer@vulnfollowup.local", "ViewerSec2026!"),
            "{\"version\": 0, \"status\": \"PENDIENTE_DE_REMEDIACION\"}")
            .andExpect(status().isForbidden());
    }

    @Test
    void versionAntiguaDevuelve409() throws Exception {
        change(analyst, "{\"version\": 0, \"status\": \"PENDIENTE_DE_REMEDIACION\"}").andExpect(status().isOk());
        change(analyst, "{\"version\": 0, \"status\": \"ABIERTA\"}").andExpect(status().isConflict());
    }

    @Test
    void datosNoValidosDevuelven400() throws Exception {
        // Saltarse un paso, estado inventado, sin version, sin cambios y responsable VIEWER
        change(analyst, "{\"version\": 0, \"status\": \"CERRADA\"}").andExpect(status().isBadRequest());
        change(analyst, "{\"version\": 0, \"status\": \"OTRO\"}").andExpect(status().isBadRequest());
        change(analyst, "{\"status\": \"PENDIENTE_DE_REMEDIACION\"}").andExpect(status().isBadRequest());
        change(analyst, "{\"version\": 0}").andExpect(status().isBadRequest());
        change(analyst, "{\"version\": 0, \"assigneeEmail\": \"viewer@vulnfollowup.local\"}")
            .andExpect(status().isBadRequest());
    }

    @Test
    void resolverSinEvidenciaDevuelve400() throws Exception {
        change(analyst, "{\"version\": 0, \"status\": \"PENDIENTE_DE_REMEDIACION\"}").andExpect(status().isOk());
        change(analyst, "{\"version\": 1, \"status\": \"RESUELTA\"}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Para pasar a RESUELTA hay que indicar una evidencia"));
    }

    @Test
    void vulnerabilidadInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/vulnerabilities/NO-EXISTE/events").header(HttpHeaders.AUTHORIZATION, analyst))
            .andExpect(status().isNotFound());
    }

    @Test
    void losResponsablesPosiblesNoIncluyenViewers() throws Exception {
        mockMvc.perform(get("/api/users/assignees").header(HttpHeaders.AUTHORIZATION, analyst))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.email == 'analyst@vulnfollowup.local')]").exists())
            .andExpect(jsonPath("$[?(@.role == 'VIEWER')]").doesNotExist());
    }

    private ResultActions change(String token, String body) throws Exception {
        return mockMvc.perform(patch("/api/vulnerabilities/" + identifier + "/status")
            .header(HttpHeaders.AUTHORIZATION, token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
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
