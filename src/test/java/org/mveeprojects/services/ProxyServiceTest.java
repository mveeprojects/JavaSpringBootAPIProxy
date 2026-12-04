package org.mveeprojects.services;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.mveeprojects.CommonTestUtils;
import org.mveeprojects.model.*;
import org.mveeprojects.utils.HttpUtils;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mveeprojects.config.ServiceName.HISTORY;
import static org.mveeprojects.config.ServiceName.INFO;

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class ProxyServiceTest implements CommonTestUtils {

    HttpServer downstream;

    ProxyService proxyService;

    @BeforeEach
    void startDownstream() throws IOException {
        downstream = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        downstream.createContext("/customer/info/abc", exchange -> respond(exchange, 200, body));
        downstream.createContext("/customer/history/abc", exchange -> respond(exchange, 500, "{}"));
        downstream.createContext("/customer/info/plain", exchange -> respond(exchange, 200, "not json"));
        downstream.start();

        String host = "http://localhost:" + downstream.getAddress().getPort();
        HttpUtils httpUtils = new HttpUtils(CommonTestUtils.downstreamConfig(host));
        proxyService = new ProxyService(httpUtils, JsonMapper.builder().build(), HttpClient.newHttpClient());
    }

    @AfterEach
    void stopDownstream() {
        downstream.stop(0);
    }

    @Test
    void callDownstreamAPIs_returns_one_result_per_service() {
        List<HttpResult> results = proxyService.callDownstreamAPIs(id);
        assertThat(results).extracting(HttpResult::getServiceName).containsExactly(INFO, HISTORY);
        assertThat(results.get(0)).isInstanceOf(SuccessResult.class);
        assertThat(results.get(1)).isInstanceOf(DownstreamServerErrorResult.class);
    }

    @Test
    void callDownstreamAPI_obfuscates_successful_response() {
        HttpResult actual = proxyService.callDownstreamAPI(INFO, id);
        assertThat(actual.getPath()).isEqualTo(path);
        assertThat(actual.getResponseBody()).contains(HttpUtils.OBFUSCATION_PLACEHOLDER).doesNotContain("mark@mveeprojects.com");
    }

    @Test
    void callDownstreamAPI_unknown_customer_is_client_error() {
        assertThat(proxyService.callDownstreamAPI(INFO, "nobody")).isInstanceOf(DownstreamClientErrorResult.class);
    }

    @Test
    void callDownstreamAPI_omits_non_json_body() {
        assertThat(proxyService.callDownstreamAPI(INFO, "plain").getResponseBody()).doesNotContain("not json");
    }

    @Test
    void callDownstreamAPI_bad_input_is_bad_request() {
        HttpResult actual = proxyService.callDownstreamAPI(INFO, "blah blah");
        assertThat(actual).isInstanceOf(BadRequestErrorResult.class);
        assertThat(actual.getResponseBody()).contains("Illegal character in path");
    }

    @Test
    void callDownstreamAPI_unreachable_downstream_is_unknown_error() {
        downstream.stop(0);
        assertThat(proxyService.callDownstreamAPI(INFO, id)).isInstanceOf(UnknownErrorResult.class);
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String response) throws IOException {
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
