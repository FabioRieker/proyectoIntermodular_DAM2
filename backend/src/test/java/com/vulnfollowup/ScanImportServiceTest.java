package com.vulnfollowup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.vulnfollowup.nvd.NvdCve;
import com.vulnfollowup.scan.Finding;
import com.vulnfollowup.service.ScanImportService;

@SpringBootTest
class ScanImportServiceTest {

    private static final String ANALYST = "analyst@vulnfollowup.local";

    private final String suffix = UUID.randomUUID().toString().substring(0, 8);
    private final String cve = "TEST-CVE-" + suffix;
    private final String firstAsset = "TEST-A1-" + suffix;
    private final String secondAsset = "TEST-A2-" + suffix;

    @Autowired
    private ScanImportService importService;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void createAssets() {
        for (String code : List.of(firstAsset, secondAsset)) {
            jdbc.update("""
                INSERT INTO assets (code, name, type, owner_id, environment)
                SELECT ?, 'Activo de prueba', 'API', id, 'PRUEBAS' FROM users WHERE email = ?""", code, ANALYST);
        }
    }

    @AfterEach
    void deleteTestData() {
        TestData.deleteVulnerabilities(jdbc, cve);
        jdbc.update("DELETE FROM assets WHERE code IN (?, ?)", firstAsset, secondAsset);
    }

    @Test
    void repetirElAnalisisNoDuplica() {
        Finding finding = finding("3.1", "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H");

        assertTrue(importService.save(finding, firstAsset, ANALYST), "la primera vez se crea");
        assertFalse(importService.save(finding, firstAsset, ANALYST), "ya estaba guardada");
        assertTrue(importService.save(finding, secondAsset, ANALYST), "se enlaza con el otro activo");

        assertEquals(1, count("SELECT count(*) FROM vulnerabilities WHERE identifier = ?"));
        assertEquals(2, count("""
            SELECT count(*) FROM vulnerability_assets va JOIN vulnerabilities v ON v.id = va.vulnerability_id
            WHERE v.identifier = ?"""));
    }

    @Test
    void sinNotaCvss31NoSeGuarda() {
        assertFalse(importService.save(new Finding(cve, "lodash", "4.17.15", null, "HIGH", null), firstAsset, ANALYST));
        assertFalse(importService.save(finding("4.0", "CVSS:4.0/AV:N"), firstAsset, ANALYST));
        assertEquals(0, count("SELECT count(*) FROM vulnerabilities WHERE identifier = ?"));
    }

    @Test
    void activoInexistenteSeRechaza() {
        assertThrows(IllegalArgumentException.class, () -> importService.checkAsset("NO-EXISTE-" + suffix));
    }

    private Finding finding(String version, String vector) {
        return new Finding(cve, "lodash", "4.17.15", "4.17.21", "CRITICAL",
            new NvdCve(cve, "Descripción oficial", "2024-01-01", version, vector, 9.8, "CRITICAL", List.of()));
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class, cve);
    }

}
