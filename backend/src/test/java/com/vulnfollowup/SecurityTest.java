package com.vulnfollowup;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void laPaginaDeInicioEsPublica() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.api").value("VulnFollowUp"));
    }

    @Test
    void sinTokenDevuelve401SinCabeceraBasic() throws Exception {
        mockMvc.perform(get("/api/assets"))
            .andExpect(status().isUnauthorized())
            .andExpect(header().doesNotExist(HttpHeaders.WWW_AUTHENTICATE))
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.path").value("/api/assets"));
    }

    @Test
    void conTokenInventadoDevuelve401() throws Exception {
        mockMvc.perform(get("/api/assets").header(HttpHeaders.AUTHORIZATION, "Bearer esto.no.vale"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void analystNoPuedeCargarElCatalogo() throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"analyst@vulnfollowup.local\",\"password\":\"AnalystSec2026!\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        mockMvc.perform(multipart("/api/catalog/import")
                .file("providers", "[]".getBytes())
                .file("assets", "[]".getBytes())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + JsonPath.read(response, "$.token")))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403))
            .andExpect(jsonPath("$.path").value("/api/catalog/import"));
    }

}
