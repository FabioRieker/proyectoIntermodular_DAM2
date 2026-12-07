package com.vulnfollowup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardAndReportTest {

    private final String identifier = "TEST-INF-" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void deleteTestData() {
        TestData.deleteVulnerabilities(jdbc, identifier + "%");
    }

    @Test
    void elResumenCuentaPorSeveridadEstadoYVencidas() throws Exception {
        String before = getBody("/api/dashboard/summary");
        insertCritical("-A", "ABIERTA");
        insertCritical("-C", "CERRADA");
        String after = getBody("/api/dashboard/summary");

        // Se compara con el valor anterior porque la base puede tener más datos
        assertEquals(2, difference(before, after, "$.total"));
        assertEquals(1, difference(before, after, "$.pending"));
        assertEquals(1, difference(before, after, "$.overdue"));
        assertEquals(2, difference(before, after, "$.bySeverity.CRITICA"));
        assertEquals(0, difference(before, after, "$.bySeverity.BAJA"));
        assertEquals(1, difference(before, after, "$.byStatus.CERRADA"));
    }

    @Test
    void elInformeSoloTieneLasPendientes() throws Exception {
        insertCritical("-A", "ABIERTA");
        insertCritical("-C", "CERRADA");
        String token = bearer("analyst@vulnfollowup.local", "AnalystSec2026!");

        String body = mockMvc.perform(post("/api/reports").header(HttpHeaders.AUTHORIZATION, token))
            .andExpect(status().isAccepted())
            .andReturn().getResponse().getContentAsString();
        String url = "/api/reports/" + JsonPath.read(body, "$.id");

        String status = "EN_CURSO";
        for (int i = 0; i < 200 && status.equals("EN_CURSO"); i++) {
            Thread.sleep(50);
            status = JsonPath.read(getBody(url), "$.status");
        }

        assertEquals("COMPLETADO", status);
        String csv = getBody(url + "/csv");
        assertTrue(csv.contains(identifier + "-A"));
        assertTrue(!csv.contains(identifier + "-C"));
        assertTrue(getBody(url + "/html").contains(identifier + "-A"));
    }

    @Test
    void permisosYErrores() throws Exception {
        String viewer = bearer("viewer@vulnfollowup.local", "ViewerSec2026!");
        mockMvc.perform(get("/api/dashboard/summary")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/reports").header(HttpHeaders.AUTHORIZATION, viewer))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reports/" + UUID.randomUUID() + "/csv").header(HttpHeaders.AUTHORIZATION, viewer))
            .andExpect(status().isNotFound());
    }

    // Caso crítico con la fecha objetivo vencida ayer
    private void insertCritical(String suffix, String status) {
        jdbc.update("""
            INSERT INTO vulnerabilities (identifier, title, description, detected_on, status, due_date)
            VALUES (?, 'Caso de prueba', 'Prueba', CURRENT_DATE, ?, CURRENT_DATE - 1)""", identifier + suffix, status);
        jdbc.update("""
            INSERT INTO cvss_assessments (vulnerability_id, assessor_id, cvss_version, vector, base_score)
            SELECT v.id, u.id, '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H', 9.8
            FROM vulnerabilities v, users u
            WHERE v.identifier = ? AND u.email = 'analyst@vulnfollowup.local'""", identifier + suffix);
    }

    private static int difference(String before, String after, String path) {
        return JsonPath.<Integer>read(after, path) - JsonPath.<Integer>read(before, path);
    }

    private String getBody(String url) throws Exception {
        return mockMvc.perform(get(url)
                .header(HttpHeaders.AUTHORIZATION, bearer("viewer@vulnfollowup.local", "ViewerSec2026!")))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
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
