package cn.iocoder.yudao.module.showroom.release;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomPublicReleaseReadbackVerifierTest {

    @Test
    void shouldVerifyCurrentManifestAndRootDocumentThroughPublicWebsiteOrigin() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.endsWith("/release/current")) {
                writeJson(exchange, "{\"releaseId\":\"rel-1\",\"manifestHash\":\"hash-1\"}");
                return;
            }
            if (path.endsWith("/release/rel-1/manifest")) {
                writeJson(exchange, "{\"releaseId\":\"rel-1\",\"manifestHash\":\"hash-1\"}");
                return;
            }
            if (path.endsWith("/release/rel-1/documents/website-index.json")) {
                writeJson(exchange, "{\"releaseId\":\"rel-1\",\"documentId\":\"website-index\"}");
                return;
            }
            writeText(exchange, 404, "application/json", "{}");
        });
        server.start();
        try {
            var verifier = new ShowroomPublicReleaseReadbackVerifier(
                    "http://127.0.0.1:" + server.getAddress().getPort(), HttpClient.newHttpClient());

            assertDoesNotThrow(() -> verifier.verify("yingtai-showroom", "TEST",
                    "rel-1", "hash-1", "website-index"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void shouldFailWhenPublicWebsiteReturnsHtmlInsteadOfCurrentReleaseJson() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/", exchange -> writeText(exchange, 200, "text/html", "<html></html>"));
        server.start();
        try {
            var verifier = new ShowroomPublicReleaseReadbackVerifier(
                    "http://127.0.0.1:" + server.getAddress().getPort(), HttpClient.newHttpClient());

            IllegalStateException exception = assertThrows(IllegalStateException.class,
                    () -> verifier.verify("yingtai-showroom", "TEST", "rel-1", "hash-1", "website-index"));

            assertTrue(exception.getMessage().contains("SHOWROOM_RELEASE_PUBLIC_READBACK_FAILED"));
            assertTrue(exception.getMessage().contains("expected application/json"));
        } finally {
            server.stop(0);
        }
    }

    private static void writeJson(HttpExchange exchange, String body) throws IOException {
        writeText(exchange, 200, "application/json", body);
    }

    private static void writeText(HttpExchange exchange, int status, String contentType, String body)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
