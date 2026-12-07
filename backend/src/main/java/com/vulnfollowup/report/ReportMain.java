package com.vulnfollowup.report;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Programa que se ejecuta como proceso hijo (lo lanza ReportRunner con ProcessBuilder).
 * Lee un fichero con una vulnerabilidad por línea (campos separados por tabulador; la primera línea
 * es la cabecera) y genera el informe en CSV y en HTML.
 * No usa Spring ni la base de datos.
 * Códigos de salida: 0 correcto, 1 error al leer o escribir, 2 argumentos incorrectos.
 */
public class ReportMain {

    public static void main(String[] args) {
        if (args.length != 3) {
            System.err.println("Uso: ReportMain <datos.tsv> <salida.csv> <salida.html>");
            System.exit(2);
        }
        try {
            List<String> lines = Files.readAllLines(Path.of(args[0]));
            System.out.println("Leídas " + (lines.size() - 1) + " vulnerabilidades");
            Files.writeString(Path.of(args[1]), toCsv(lines));
            Files.writeString(Path.of(args[2]), toHtml(lines));
            System.out.println("Informe CSV y HTML generado");
        } catch (IOException e) {
            System.err.println("No se pudo generar el informe: " + e);
            System.exit(1);
        }
    }

    static String toCsv(List<String> lines) {
        // ﻿ (BOM) y punto y coma: así Excel en español abre bien las tildes y las columnas
        StringBuilder csv = new StringBuilder("﻿");
        for (String line : lines) {
            String[] fields = line.split("\t", -1);
            for (int i = 0; i < fields.length; i++) {
                if (i > 0) {
                    csv.append(';');
                }
                csv.append(csvField(fields[i]));
            }
            csv.append("\r\n");
        }
        return csv.toString();
    }

    // Un texto que empieza por = + - @ Excel lo ejecutaría como fórmula: se le pone un apóstrofo delante
    private static String csvField(String field) {
        if (!field.isEmpty() && "=+-@".indexOf(field.charAt(0)) >= 0) {
            field = "'" + field;
        }
        return "\"" + field.replace("\"", "\"\"") + "\"";
    }

    static String toHtml(List<String> lines) {
        StringBuilder html = new StringBuilder("""
            <!DOCTYPE html>
            <html lang="es">
            <head>
            <meta charset="UTF-8">
            <title>VulnFollowUp - Vulnerabilidades pendientes</title>
            <style>
            body { font-family: sans-serif; margin: 2em; }
            table { border-collapse: collapse; width: 100%; }
            th, td { border: 1px solid #999; padding: 6px; text-align: left; }
            th { background: #1e3a8a; color: white; }
            </style>
            </head>
            <body>
            <h1>Vulnerabilidades pendientes</h1>
            """);
        html.append("<p>Total: ").append(lines.size() - 1).append("</p>\n<table>\n");
        for (int i = 0; i < lines.size(); i++) {
            String tag = i == 0 ? "th" : "td";
            html.append("<tr>");
            for (String field : lines.get(i).split("\t", -1)) {
                html.append('<').append(tag).append('>').append(escapeHtml(field))
                    .append("</").append(tag).append('>');
            }
            html.append("</tr>\n");
        }
        return html.append("</table>\n</body>\n</html>\n").toString();
    }

    // Para que un título con <script> se vea como texto y no se ejecute
    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

}
