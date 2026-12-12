package org.example;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Valódi HTTP szerverként futó álbackend a gateway tesztjeihez (JDK beépített HttpServer).
 * Rögzíti az utolsó beérkezett kérést, és a beállított választ adja vissza.
 */
public final class FakeBackend implements AutoCloseable {

    /** Az utolsó kérés, ahogy a backend látta. */
    public record Received(String method, String path, String query, Map<String, List<String>> headers,
                           String body) {
        public String header(String name) {
            return headers.entrySet().stream()
                    .filter(e -> e.getKey().equalsIgnoreCase(name))
                    .map(e -> e.getValue().get(0))
                    .findFirst()
                    .orElse(null);
        }
    }

    /** A következő válasz. */
    public record Reply(int status, String contentType, String body, Map<String, String> extraHeaders,
                        long delayMillis) {
        public static Reply json(int status, String body) {
            return new Reply(status, "application/json", body, Map.of(), 0);
        }
    }

    private final HttpServer server;
    private final AtomicReference<Received> lastRequest = new AtomicReference<>();
    private final AtomicReference<Reply> nextReply = new AtomicReference<>(Reply.json(200, "{}"));

    public FakeBackend() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        // párhuzamos kiszolgálás: a lassú válasz teszt ne tartsa fel a következő kéréseket
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public void reply(Reply reply) {
        nextReply.set(reply);
    }

    public Received last() {
        return lastRequest.get();
    }

    private void handle(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        lastRequest.set(new Received(exchange.getRequestMethod(), exchange.getRequestURI().getRawPath(),
                exchange.getRequestURI().getRawQuery(), Map.copyOf(exchange.getRequestHeaders()), body));
        Reply reply = nextReply.get();
        if (reply.delayMillis() > 0) {
            try {
                Thread.sleep(reply.delayMillis());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
        byte[] bytes = reply.body().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", reply.contentType());
        exchange.getResponseHeaders().set("Set-Cookie", "internal=secret");
        exchange.getResponseHeaders().set("Server", "internal-backend");
        reply.extraHeaders().forEach((name, value) -> exchange.getResponseHeaders().set(name, value));
        if (reply.status() == 204) {
            exchange.sendResponseHeaders(204, -1);
        } else {
            exchange.sendResponseHeaders(reply.status(), bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }
        exchange.close();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
