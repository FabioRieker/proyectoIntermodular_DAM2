package com.vulnfollowup.report;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class ReportMainTest {

    @Test
    void elCsvEscapaComillasYFormulas() {
        String csv = ReportMain.toCsv(List.of("Id\tTítulo", "V-1\tTexto \"raro\"; con punto y coma", "V-2\t=1+1"));

        assertTrue(csv.contains("\"V-1\";\"Texto \"\"raro\"\"; con punto y coma\""));
        assertTrue(csv.contains("\"V-2\";\"'=1+1\""));
    }

    @Test
    void elHtmlNoEjecutaCodigoDeLosDatos() {
        String html = ReportMain.toHtml(List.of("Id\tTítulo", "V-1\t<script>alert(1)</script>"));

        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;"));
        assertTrue(html.contains("Total: 1"));
    }

}
