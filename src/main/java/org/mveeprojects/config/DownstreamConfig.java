package org.mveeprojects.config;

import java.util.List;
import java.util.Map;

import static org.mveeprojects.config.ServiceName.HISTORY;
import static org.mveeprojects.config.ServiceName.INFO;

public record DownstreamConfig(APIConfig infoConfig, APIConfig historyConfig, List<String> obfuscationKeywords) {

    private APIConfig configFor(ServiceName serviceName) {
        return Map.of(INFO, infoConfig, HISTORY, historyConfig).get(serviceName);
    }

    public String getApiHostname(ServiceName serviceName) {
        return configFor(serviceName).hostname();
    }

    public String getPath(ServiceName serviceName) {
        return configFor(serviceName).path();
    }
}
