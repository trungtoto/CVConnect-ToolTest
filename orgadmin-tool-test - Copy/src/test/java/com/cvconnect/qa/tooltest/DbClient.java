package com.cvconnect.qa.tooltest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

final class DbClient {
    List<String> pgQuery(String sql) {
        return run(
                "docker", "exec", "postgres-cvconnect", "psql",
                "-U", "postgres", "-d", "cvconnect-core-service",
                "-t", "-A", "-c", sql
        );
    }

    String pgScalar(String sql) {
        List<String> rows = pgQuery(sql);
        return rows.isEmpty() ? "" : rows.get(0);
    }

    List<String> mysqlQuery(String sql) {
        return run(
                "docker", "exec", "mysql-cvconnect", "mysql",
                "-N", "-B", "-uroot", "-proot", "-D", "cvconnect-user-service",
                "-e", sql
        ).stream().filter(line -> !line.startsWith("mysql:")).toList();
    }

    String mysqlScalar(String sql) {
        List<String> rows = mysqlQuery(sql);
        return rows.isEmpty() ? "" : rows.get(0);
    }

    private List<String> run(String... command) {
        try {
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .start();
            boolean finished = process.waitFor(Duration.ofSeconds(30).toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!finished) {
                process.destroyForcibly();
                throw new RuntimeException("DB command timed out: " + String.join(" ", command));
            }
            if (process.exitValue() != 0) {
                throw new RuntimeException("DB command failed (" + process.exitValue() + "): "
                        + String.join(" ", command) + System.lineSeparator() + output);
            }
            List<String> rows = new ArrayList<>();
            for (String line : output.split("\\R")) {
                if (!line.isBlank()) {
                    rows.add(line.trim());
                }
            }
            return rows;
        } catch (IOException exception) {
            throw new RuntimeException("Unable to execute DB command. Is Docker running?", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("DB command interrupted", exception);
        }
    }
}
