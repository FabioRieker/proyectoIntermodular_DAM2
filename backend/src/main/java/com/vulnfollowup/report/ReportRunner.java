package com.vulnfollowup.report;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lanza ReportMain en otra máquina virtual de Java con ProcessBuilder y controla su salida,
 * su código de retorno y el tiempo máximo.
 */
public class ReportRunner {

    private static final Logger log = LoggerFactory.getLogger(ReportRunner.class);

    private final List<String> command;
    private final long timeoutSeconds;

    public ReportRunner(List<String> command, long timeoutSeconds) {
        this.command = command;
        this.timeoutSeconds = timeoutSeconds;
    }

    public void run(Path data, Path csv, Path html) throws IOException, InterruptedException {
        List<String> fullCommand = new ArrayList<>(command);
        fullCommand.addAll(List.of(data.toString(), csv.toString(), html.toString()));

        File output = File.createTempFile("informe-", ".log");
        try {
            Process process = new ProcessBuilder(fullCommand)
                .redirectErrorStream(true) // los errores van al mismo fichero que la salida normal
                .redirectOutput(output)
                .start();
            log.info("Proceso hijo del informe lanzado (pid {})", process.pid());

            boolean finished;
            try {
                finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                process.destroyForcibly(); // el backend se está parando: no dejar el proceso suelto
                throw e;
            }
            if (!finished) {
                process.destroyForcibly();
                throw new IOException("El proceso del informe tardó más de " + timeoutSeconds + " segundos");
            }

            String text = Files.readString(output.toPath()).strip();
            log.info("Proceso hijo {} terminado con código {}. Salida: {}", process.pid(), process.exitValue(), text);
            if (process.exitValue() != 0) {
                throw new IOException("El proceso del informe terminó con código " + process.exitValue());
            }
        } finally {
            output.delete();
        }
    }

    /**
     * Comando para ejecutar ReportMain con el mismo Java que el backend.
     * Dentro del jar de Spring Boot las clases están en BOOT-INF/classes y "java -cp" no las encuentra,
     * por eso ahí se usa el PropertiesLauncher que trae el propio jar.
     */
    public static List<String> defaultCommand() {
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.add("-Dfile.encoding=UTF-8");
        command.add("-Dstdout.encoding=UTF-8");
        command.add("-Dstderr.encoding=UTF-8");

        String location = ReportMain.class.getProtectionDomain().getCodeSource().getLocation().toString();
        if (location.contains("BOOT-INF")) {
            command.add("-Dloader.main=" + ReportMain.class.getName());
            command.add("-cp");
            command.add(System.getProperty("java.class.path"));
            command.add("org.springframework.boot.loader.launch.PropertiesLauncher");
        } else {
            command.add("-cp");
            command.add(classesFolder());
            command.add(ReportMain.class.getName());
        }
        return command;
    }

    private static String classesFolder() {
        try {
            return Path.of(ReportMain.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        } catch (URISyntaxException e) {
            throw new IllegalStateException("No se encuentra la carpeta de clases", e);
        }
    }

}
