package com.vulnfollowup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import com.vulnfollowup.dto.RemediationRequest;
import com.vulnfollowup.service.RemediationService;

/**
 * Condición de carrera: dos analistas modifican la misma vulnerabilidad a la vez.
 * Ejecutar solo esta prueba: ./mvnw test -Dtest=ConcurrentUpdateTest
 */
@SpringBootTest
class ConcurrentUpdateTest {

    private final String identifier = "TEST-CONC-" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private RemediationService remediationService;

    @BeforeEach
    void createVulnerability() {
        jdbc.update("""
            INSERT INTO vulnerabilities (identifier, title, description, detected_on)
            VALUES (?, 'Caso de prueba', 'Prueba de concurrencia', CURRENT_DATE)
            """, identifier);
    }

    @AfterEach
    void deleteTestData() {
        TestData.deleteVulnerabilities(jdbc, identifier);
    }

    @Test
    void sinProteccionSePierdeUnaActualizacion() throws Exception {
        // La barrera hace que los dos hilos lean antes de que ninguno escriba
        CyclicBarrier bothHaveRead = new CyclicBarrier(2);

        // Ana cambia el título y Luis la descripción, pero cada uno guarda la fila entera que leyó
        Thread ana = new Thread(() -> saveWithoutProtection(bothHaveRead, "Título de Ana", null));
        Thread luis = new Thread(() -> saveWithoutProtection(bothHaveRead, null, "Descripción de Luis"));
        ana.start();
        luis.start();
        ana.join();
        luis.join();

        Map<String, Object> row = read();
        boolean anaSaved = row.get("title").equals("Título de Ana");
        boolean luisSaved = row.get("description").equals("Descripción de Luis");
        System.out.println("SIN protección -> cambio de Ana: " + anaSaved + ", cambio de Luis: " + luisSaved);
        assertTrue(anaSaved != luisSaved, "Uno de los dos cambios se tiene que haber perdido");
    }

    @Test
    void conVersionSoloEntraUnaYLaOtraSeEntera() throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        AtomicInteger saved = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        // Los dos han visto la versión 0 del caso
        Runnable change = () -> {
            try {
                start.await();
                remediationService.update(identifier,
                    new RemediationRequest(0L, "PENDIENTE_DE_REMEDIACION", null, null, null, null),
                    "analyst@vulnfollowup.local");
                saved.incrementAndGet();
            } catch (ObjectOptimisticLockingFailureException e) {
                rejected.incrementAndGet();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };
        Thread ana = new Thread(change);
        Thread luis = new Thread(change);
        ana.start();
        luis.start();
        ana.join();
        luis.join();

        System.out.println("CON @Version -> guardadas: " + saved + ", rechazadas (409): " + rejected);
        assertEquals(1, saved.get());
        assertEquals(1, rejected.get());
        // La rechazada hace rollback completo: tampoco deja su línea en el historial
        assertEquals(1, jdbc.queryForObject("""
            SELECT count(*) FROM remediation_events e JOIN vulnerabilities v ON v.id = e.vulnerability_id
            WHERE v.identifier = ?""", Integer.class, identifier));
    }

    private void saveWithoutProtection(CyclicBarrier bothHaveRead, String newTitle, String newDescription) {
        try {
            Map<String, Object> row = read();
            bothHaveRead.await();
            jdbc.update("UPDATE vulnerabilities SET title = ?, description = ? WHERE identifier = ?",
                newTitle != null ? newTitle : row.get("title"),
                newDescription != null ? newDescription : row.get("description"),
                identifier);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Map<String, Object> read() {
        return jdbc.queryForMap("SELECT title, description FROM vulnerabilities WHERE identifier = ?", identifier);
    }

}
