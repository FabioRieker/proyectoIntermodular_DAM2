package com.vulnfollowup.report;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReportRunnerTest {

    @TempDir
    Path folder;

    @Test
    void elProcesoHijoGeneraLosDosFicheros() throws Exception {
        Path data = Files.writeString(folder.resolve("datos.tsv"), "Id\tTítulo\nV-1\tInyección SQL\n");
        Path csv = folder.resolve("informe.csv");
        Path html = folder.resolve("informe.html");

        new ReportRunner(ReportRunner.defaultCommand(), 30).run(data, csv, html);

        assertTrue(Files.readString(csv).contains("Inyección SQL"));
        assertTrue(Files.readString(html).contains("Inyección SQL"));
    }

    @Test
    void siElProcesoHijoFallaSeAvisa() {
        // El fichero de datos no existe: ReportMain termina con código 1
        IOException e = assertThrows(IOException.class, () -> new ReportRunner(ReportRunner.defaultCommand(), 30)
            .run(folder.resolve("no-existe.tsv"), folder.resolve("a.csv"), folder.resolve("a.html")));
        assertTrue(e.getMessage().contains("código 1"));
    }

    @Test
    void siTardaDemasiadoSeCancela() {
        ReportRunner runner = new ReportRunner(List.of("sh", "-c", "sleep 30"), 1);

        IOException e = assertThrows(IOException.class,
            () -> runner.run(folder.resolve("a"), folder.resolve("b"), folder.resolve("c")));
        assertTrue(e.getMessage().contains("tardó más de 1 segundos"));
    }

}
