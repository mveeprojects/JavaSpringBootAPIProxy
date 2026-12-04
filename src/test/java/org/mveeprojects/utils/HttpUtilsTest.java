package org.mveeprojects.utils;

import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.mveeprojects.CommonTestUtils;
import org.mveeprojects.config.APIConfig;
import org.mveeprojects.model.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpRequest;
import java.time.Duration;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mveeprojects.config.ServiceName.HISTORY;
import static org.mveeprojects.config.ServiceName.INFO;
import static org.mveeprojects.utils.HttpUtils.OBFUSCATION_PLACEHOLDER;

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class HttpUtilsTest implements CommonTestUtils {

    HttpUtils httpUtils = new HttpUtils(CommonTestUtils.downstreamConfig("http://wiremock:8080"));

    JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void generateTarget_generates_URI_from_service_config() throws URISyntaxException {
        assertThat(httpUtils.generateTarget(INFO, id)).isEqualTo(new URI("http://wiremock:8080/customer/info/abc"));
        assertThat(httpUtils.generateTarget(HISTORY, id)).isEqualTo(new URI("http://wiremock:8080/customer/history/abc"));
    }

    @Test
    void generateTarget_empty_id_throws_URISyntaxException() {
        URISyntaxException e = assertThrows(URISyntaxException.class, () -> httpUtils.generateTarget(INFO, ""));
        assertEquals("Path and/or id must not be empty", e.getReason());
    }

    @Test
    void generateTarget_illegal_id_throws_URISyntaxException() {
        assertThrows(URISyntaxException.class, () -> httpUtils.generateTarget(INFO, "a b"));
    }

    @Test
    void checkHttpResponse_classifies_status_codes() {
        assertThat(httpUtils.checkHttpResponse(INFO, path, 200, id, body)).isInstanceOf(SuccessResult.class);
        assertThat(httpUtils.checkHttpResponse(INFO, path, 404, id)).isInstanceOf(DownstreamClientErrorResult.class);
        assertThat(httpUtils.checkHttpResponse(INFO, path, 503, id)).isInstanceOf(DownstreamServerErrorResult.class);
        assertThat(httpUtils.checkHttpResponse(INFO, path, 0, id)).isInstanceOf(UnknownErrorResult.class);
    }

    @Test
    void checkHttpResponse_keeps_result_details() {
        HttpResult actual = httpUtils.checkHttpResponse(INFO, path, 200, id, body);
        assertThat(actual.getServiceName()).isEqualTo(INFO);
        assertThat(actual.getPath()).isEqualTo(path);
        assertThat(actual.getStatusCode()).isEqualTo(200);
        assertThat(actual.getCustomerId()).isEqualTo(id);
        assertThat(actual.getResponseBody()).isEqualTo(body);
    }

    @Test
    void generateTarget_supports_path_template_and_query_string() throws URISyntaxException {
        HttpUtils templated = new HttpUtils(CommonTestUtils.downstreamConfig(
                new APIConfig(INFO, "http://wiremock:8080", "customers/%s/info", "verbose=true", "", ""),
                new APIConfig(HISTORY, "http://wiremock:8080", "customer/history", "", "", "")));
        assertThat(templated.generateTarget(INFO, id)).isEqualTo(new URI("http://wiremock:8080/customers/abc/info?verbose=true"));
    }

    @Test
    void buildRequest_generates_HttpRequest_correctly() {
        URI uri = URI.create("http://wiremock:8080" + path);
        HttpRequest actual = httpUtils.buildRequest(INFO, uri);
        assertThat(actual.uri()).isEqualTo(uri);
        assertThat(actual.method()).isEqualTo("GET");
        assertThat(actual.timeout()).contains(Duration.of(10, SECONDS.toChronoUnit()));
        assertThat(actual.headers().firstValue("Authorization")).isEmpty();
    }

    @Test
    void buildRequest_adds_basic_auth_when_username_configured() {
        HttpUtils authed = new HttpUtils(CommonTestUtils.downstreamConfig(
                new APIConfig(INFO, "http://wiremock:8080", "customer/info", "", "user", "pass"),
                new APIConfig(HISTORY, "http://wiremock:8080", "customer/history", "", "", "")));
        URI uri = URI.create("http://wiremock:8080" + path);
        assertThat(authed.buildRequest(INFO, uri).headers().firstValue("Authorization")).contains("Basic dXNlcjpwYXNz");
        assertThat(authed.buildRequest(HISTORY, uri).headers().firstValue("Authorization")).isEmpty();
    }

    @Test
    void checkAndObfuscate_masks_top_level_email() {
        String actual = httpUtils.checkAndObfuscate(mapper.readTree("{\"email\":\"mark@mveeprojects.com\"}")).toString();
        assertThat(actual).doesNotContain("mark@mveeprojects.com").contains(OBFUSCATION_PLACEHOLDER);
    }

    @Test
    void checkAndObfuscate_masks_nested_keyword_fields() {
        String actual = httpUtils.checkAndObfuscate(mapper.readTree(body)).toPrettyString();
        assertThat(actual).doesNotContain("mark@mveeprojects.com").doesNotContain("1234");
        assertThat(actual).contains("Mark");
    }

    @Test
    void checkAndObfuscate_masks_fields_inside_arrays() {
        JsonNode node = mapper.readTree("{\"contacts\":[{\"work_email\":\"a@b.com\"},{\"name\":\"x\"}]}");
        JsonNode actual = httpUtils.checkAndObfuscate(node);
        assertThat(actual.get("contacts").get(0).get("work_email").asString()).isEqualTo(OBFUSCATION_PLACEHOLDER);
        assertThat(actual.get("contacts").get(1).get("name").asString()).isEqualTo("x");
    }
}
