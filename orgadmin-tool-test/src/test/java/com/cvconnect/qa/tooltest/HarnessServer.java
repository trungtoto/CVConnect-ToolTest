package com.cvconnect.qa.tooltest;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

final class HarnessServer implements AutoCloseable {
    private final HttpServer server;

    HarnessServer() {
        try {
            URI harnessUri = URI.create(PathsConfig.HARNESS_URL);
            server = HttpServer.create(new InetSocketAddress(harnessUri.getHost(), harnessUri.getPort()), 0);
            server.createContext("/", exchange -> {
                Path requested = PathsConfig.HARNESS_DIR.resolve("index.html");
                String html = Files.readString(requested)
                        .replace("const apiBase = \"http://localhost:8888/api/v1\";",
                                "const apiBase = \"" + PathsConfig.BASE_URL + "\";");
                byte[] bytes = html.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream body = exchange.getResponseBody()) {
                    body.write(bytes);
                }
            });
            server.start();
        } catch (IOException exception) {
            throw new RuntimeException("Unable to start QA harness at " + PathsConfig.HARNESS_URL, exception);
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
