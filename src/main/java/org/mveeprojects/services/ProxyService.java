package org.mveeprojects.services;

import org.mveeprojects.config.ServiceName;
import org.mveeprojects.model.BadRequestErrorResult;
import org.mveeprojects.model.HttpResult;
import org.mveeprojects.utils.HttpUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.List;

/**
 * Calls each downstream REST API for a customer and returns a typed {@link HttpResult} per API
 * (success or classified error), with sensitive fields obfuscated.
 */
@Service
public class ProxyService {

    private static final Logger logger = LoggerFactory.getLogger(ProxyService.class);

    private final HttpUtils httpUtils;
    private final ObjectMapper mapper;
    private final HttpClient httpClient;

    public ProxyService(HttpUtils httpUtils, ObjectMapper mapper, HttpClient httpClient) {
        this.httpUtils = httpUtils;
        this.mapper = mapper;
        this.httpClient = httpClient;
    }

    public List<HttpResult> callDownstreamAPIs(String customerId) {
        return Arrays.stream(ServiceName.values())
                .map(serviceName -> callDownstreamAPI(serviceName, customerId))
                .toList();
    }

    public HttpResult callDownstreamAPI(ServiceName serviceName, String id) {
        URI uri;

        try {
            uri = httpUtils.generateTarget(serviceName, id);
        } catch (URISyntaxException e) {
            return new BadRequestErrorResult(serviceName, "", id, e.getReason());
        } catch (NullPointerException npe) {
            return new BadRequestErrorResult(serviceName, "", id, "Path cannot contain null elements");
        }

        HttpResult httpResult = getResponse(serviceName, uri, id);

        String responseBody = httpResult.getResponseBody();
        if (responseBody == null || responseBody.isBlank()) {
            return httpResult;
        }

        try {
            httpResult.setResponseBody(httpUtils.checkAndObfuscate(mapper.readTree(responseBody)).toPrettyString());
        } catch (JacksonException e) {
            // Non-JSON bodies can't be inspected for sensitive fields, so don't pass them through.
            logger.warn("{} returned a non-JSON body for id {}", serviceName, id);
            httpResult.setResponseBody("(non-JSON response body omitted)");
        }
        return httpResult;
    }

    protected HttpResult getResponse(ServiceName serviceName, URI uri, String id) {
        int statusCode = 0;
        try {
            HttpResponse<String> response = httpClient.send(httpUtils.buildRequest(serviceName, uri), HttpResponse.BodyHandlers.ofString());
            statusCode = response.statusCode();
            logger.info("{} {} -> {}", serviceName, uri, statusCode);
            return httpUtils.checkHttpResponse(serviceName, uri.getPath(), statusCode, id, response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return httpUtils.checkHttpResponse(serviceName, uri.getPath(), statusCode, id);
        } catch (Exception e) {
            logger.error("Request to {} at {} failed", serviceName, uri, e);
            return httpUtils.checkHttpResponse(serviceName, uri.getPath(), statusCode, id);
        }
    }
}
