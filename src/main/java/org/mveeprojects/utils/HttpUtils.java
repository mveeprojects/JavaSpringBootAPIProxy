package org.mveeprojects.utils;

import org.mveeprojects.config.APIConfig;
import org.mveeprojects.config.DownstreamConfig;
import org.mveeprojects.config.ServiceName;
import org.mveeprojects.model.*;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.node.StringNode;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.IllegalFormatException;
import java.util.List;
import java.util.Map;

import static java.util.concurrent.TimeUnit.SECONDS;

@Component
public class HttpUtils {

    public static final String OBFUSCATION_PLACEHOLDER = "************";

    private final DownstreamConfig downstreamConfig;

    public HttpUtils(DownstreamConfig downstreamConfig) {
        this.downstreamConfig = downstreamConfig;
    }

    public URI generateTarget(ServiceName serviceName, String id) throws URISyntaxException {
        APIConfig config = downstreamConfig.configFor(serviceName);
        String path = config.path();
        if (path.isEmpty() || id.isEmpty()) throw new URISyntaxException(path, "Path and/or id must not be empty");

        String pathWithId;
        try {
            pathWithId = path.contains("%") ? String.format(path, id) : path + "/" + id;
        } catch (IllegalFormatException e) {
            throw new URISyntaxException(path, "Invalid path format");
        }

        String query = config.queryString();
        String fullPath = query == null || query.isEmpty() ? pathWithId : pathWithId + "?" + query;
        return new URI(config.hostname() + "/" + fullPath);
    }

    public HttpResult checkHttpResponse(ServiceName serviceName, String path, int statusCode, String id) {
        return checkHttpResponse(serviceName, path, statusCode, id, "");
    }

    public HttpResult checkHttpResponse(ServiceName serviceName, String path, int statusCode, String id, String body) {
        return switch (statusCode / 100) {
            case 2, 3 -> new SuccessResult(serviceName, path, statusCode, id, body);
            case 4 -> new DownstreamClientErrorResult(serviceName, path, statusCode, id);
            case 5 -> new DownstreamServerErrorResult(serviceName, path, statusCode, id);
            default -> new UnknownErrorResult(serviceName, path, statusCode, id);
        };
    }

    public HttpRequest buildRequest(ServiceName serviceName, URI target) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(target)
                .timeout(Duration.of(10, SECONDS.toChronoUnit()))
                .GET();

        APIConfig config = downstreamConfig.configFor(serviceName);
        if (config.username() != null && !config.username().isEmpty()) {
            String credentials = config.username() + ":" + config.password();
            builder.header("Authorization", "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8)));
        }
        return builder.build();
    }

    /**
     * Recursively masks any field whose name contains one of the configured obfuscation keywords,
     * so sensitive values never reach the frontend.
     */
    public JsonNode checkAndObfuscate(JsonNode jsonNode) {
        if (jsonNode.isArray()) {
            jsonNode.forEach(this::checkAndObfuscate);
            return jsonNode;
        }
        if (!jsonNode.isObject()) {
            return jsonNode;
        }
        ObjectNode objectNode = (ObjectNode) jsonNode;
        List<String> keywords = downstreamConfig.obfuscationKeywords();

        for (Map.Entry<String, JsonNode> field : List.copyOf(objectNode.properties())) {
            JsonNode value = field.getValue();
            if (value.isContainer()) {
                checkAndObfuscate(value);
            } else if (keywords.stream().anyMatch(k -> field.getKey().toLowerCase().contains(k.toLowerCase()))) {
                objectNode.set(field.getKey(), StringNode.valueOf(OBFUSCATION_PLACEHOLDER));
            }
        }
        return jsonNode;
    }
}
