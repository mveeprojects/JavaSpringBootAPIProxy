package org.mveeprojects.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.util.Arrays;

import static org.mveeprojects.config.ServiceName.HISTORY;
import static org.mveeprojects.config.ServiceName.INFO;

@Configuration
public class ConfigReader {

    @Bean
    public DownstreamConfig downstreamConfig(
            @Value("${infoapi.host}") String infoApiHost,
            @Value("${infoapi.path}") String infoApiPath,
            @Value("${infoapi.query:}") String infoApiQuery,
            @Value("${infoapi.username:}") String infoApiUsername,
            @Value("${infoapi.password:}") String infoApiPassword,
            @Value("${historyapi.host}") String historyApiHost,
            @Value("${historyapi.path}") String historyApiPath,
            @Value("${historyapi.query:}") String historyApiQuery,
            @Value("${historyapi.username:}") String historyApiUsername,
            @Value("${historyapi.password:}") String historyApiPassword,
            @Value("${obfuscation.keywords}") String[] obfuscationKeywords) {
        return new DownstreamConfig(
                new APIConfig(INFO, infoApiHost, infoApiPath, infoApiQuery, infoApiUsername, infoApiPassword),
                new APIConfig(HISTORY, historyApiHost, historyApiPath, historyApiQuery, historyApiUsername, historyApiPassword),
                Arrays.stream(obfuscationKeywords).toList());
    }

    @Bean
    public HttpClient httpClient() {
        return HttpClient.newHttpClient();
    }
}
