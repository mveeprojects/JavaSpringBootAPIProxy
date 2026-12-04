package org.mveeprojects.controllers;

import com.slack.api.bolt.socket_mode.SocketModeApp;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@code GET /health} on {@code server.port}, served by the JDK's built-in {@link HttpServer} — Socket Mode
 * is outbound-only, so this is the app's only inbound surface and doesn't warrant a servlet container.
 * Returns {@code 200} when UP and {@code 503} when Slack is configured but its connection is down.
 */
@Component
public class HealthServer {

    private static final Logger logger = LoggerFactory.getLogger(HealthServer.class);

    private final SocketModeApp socketModeApp;
    private final ObjectMapper objectMapper;
    private final int port;

    private HttpServer httpServer;

    public HealthServer(@Autowired(required = false) SocketModeApp socketModeApp,
                        ObjectMapper objectMapper,
                        @Value("${server.port:8080}") int port) {
        this.socketModeApp = socketModeApp;
        this.objectMapper = objectMapper;
        this.port = port;
    }

    @PostConstruct
    public void start() throws IOException {
        httpServer = HttpServer.create(new InetSocketAddress(port), 0);
        httpServer.createContext("/health", this::handleHealth);
        httpServer.start();
        logger.info("Health server listening on port {} at /health", httpServer.getAddress().getPort());
    }

    @PreDestroy
    public void stop() {
        if (httpServer != null) {
            httpServer.stop(0);
        }
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            Map<String, Object> health = buildHealth();
            byte[] body = objectMapper.writeValueAsBytes(health);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders("UP".equals(health.get("status")) ? 200 : 503, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        }
    }

    Map<String, Object> buildHealth() {
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("application", "Auxilium");

        if (socketModeApp == null) {
            health.put("status", "UP");
            health.put("slack", "NOT_CONFIGURED");
            return health;
        }

        boolean connected = socketModeApp.getClient() != null && !socketModeApp.isClientStopped();
        health.put("status", connected ? "UP" : "DEGRADED");
        health.put("slack", connected ? "CONNECTED" : "DISCONNECTED");
        return health;
    }
}
