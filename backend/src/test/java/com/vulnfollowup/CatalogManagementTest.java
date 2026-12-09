package com.vulnfollowup;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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

// Alta y filtrado de activos (ADMIN y ANALYST) y gestión de proveedores (solo ADMIN)
@SpringBootTest
@AutoConfigureMockMvc
class CatalogManagementTest {

    private final String suffix = UUID.randomUUID().toString().substring(0, 8);
    private final String assetCode = "TEST-ACT-" + suffix;
    private final String providerCode = "TEST-PRV-" + suffix;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void deleteTestData() {
        jdbc.update("DELETE FROM assets WHERE code = ?", assetCode);
        jdbc.update("DELETE FROM providers WHERE code = ?", providerCode);
    }

    @Test
    void analystDaDeAltaUnActivoYSaleEnElFiltro() throws Exception {
        mockMvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, token("analyst", "AnalystSec2026!"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assetJson(assetCode)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value(assetCode))
            .andExpect(jsonPath("$.ownerEmail").value("analyst@vulnfollowup.local"))
            .andExpect(jsonPath("$.active").value(true));

        mockMvc.perform(get("/api/assets").param("type", "BASE_DATOS").param("environment", "PRUEBAS")
                .header(HttpHeaders.AUTHORIZATION, token("viewer", "ViewerSec2026!")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.code == '%s')].name", assetCode).value("BD de prueba"));

        // Con otro tipo ya no aparece
        mockMvc.perform(get("/api/assets").param("type", "API")
                .header(HttpHeaders.AUTHORIZATION, token("viewer", "ViewerSec2026!")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.code == '%s')]", assetCode).isEmpty());
    }

    @Test
    void viewerNoPuedeDarDeAltaActivos() throws Exception {
        mockMvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, token("viewer", "ViewerSec2026!"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assetJson(assetCode)))
            .andExpect(status().isForbidden());
    }

    @Test
    void activoRepetidoDevuelve409YDatosIncompletos400() throws Exception {
        String analyst = token("analyst", "AnalystSec2026!");
        mockMvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, analyst)
                .contentType(MediaType.APPLICATION_JSON).content(assetJson(assetCode)))
            .andExpect(status().isCreated());
        mockMvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, analyst)
                .contentType(MediaType.APPLICATION_JSON).content(assetJson(assetCode)))
            .andExpect(status().isConflict());
        mockMvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, analyst)
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"X\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void analystNoPuedeGestionarProveedores() throws Exception {
        mockMvc.perform(post("/api/providers").header(HttpHeaders.AUTHORIZATION, token("analyst", "AnalystSec2026!"))
                .contentType(MediaType.APPLICATION_JSON).content(providerJson(providerCode)))
            .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/providers/PRV-NUBE")
                .header(HttpHeaders.AUTHORIZATION, token("analyst", "AnalystSec2026!")))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminCreaYBorraUnProveedor() throws Exception {
        String admin = token("admin", "AdminSec2026!");
        mockMvc.perform(post("/api/providers").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content(providerJson(providerCode)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.criticality").value("MEDIA"));

        mockMvc.perform(delete("/api/providers/" + providerCode).header(HttpHeaders.AUTHORIZATION, admin))
            .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/providers/" + providerCode).header(HttpHeaders.AUTHORIZATION, admin))
            .andExpect(status().isNotFound());
    }

    @Test
    void noSeBorraUnProveedorConActivos() throws Exception {
        String admin = token("admin", "AdminSec2026!");
        mockMvc.perform(post("/api/providers").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content(providerJson(providerCode)))
            .andExpect(status().isCreated());
        String asset = assetJson(assetCode).replace("}", ",\"providerCode\":\"" + providerCode + "\"}");
        mockMvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content(asset))
            .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/providers/" + providerCode).header(HttpHeaders.AUTHORIZATION, admin))
            .andExpect(status().isConflict());
    }

    @Test
    void criticidadNoValidaDevuelve400() throws Exception {
        mockMvc.perform(post("/api/providers").header(HttpHeaders.AUTHORIZATION, token("admin", "AdminSec2026!"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(providerJson(providerCode).replace("MEDIA", "ENORME")))
            .andExpect(status().isBadRequest());
    }

    private static String assetJson(String code) {
        return """
            {"code":"%s","name":"BD de prueba","type":"BASE_DATOS","environment":"PRUEBAS"}""".formatted(code);
    }

    private static String providerJson(String code) {
        return """
            {"code":"%s","name":"Proveedor de prueba","service":"Copias de seguridad","criticality":"MEDIA",
             "contractRef":"C-2026-01","reviewDate":"2027-06-30","contact":"soporte@prueba.example"}""".formatted(code);
    }

    private String token(String user, String password) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + user + "@vulnfollowup.local\",\"password\":\"" + password + "\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(response, "$.token");
    }

}
