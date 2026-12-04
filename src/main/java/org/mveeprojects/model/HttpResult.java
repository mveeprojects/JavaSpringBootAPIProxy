package org.mveeprojects.model;

import org.mveeprojects.config.ServiceName;

public abstract class HttpResult {

    private final ServiceName serviceName;

    private final String path;

    private final int statusCode;

    private final String customerId;

    private String responseBody = "{}";

    public HttpResult(ServiceName serviceName, String path, int statusCode, String customerId) {
        this.serviceName = serviceName;
        this.path = path;
        this.statusCode = statusCode;
        this.customerId = customerId;
    }

    public HttpResult(ServiceName serviceName, String path, int statusCode, String customerId, String responseBody) {
        this(serviceName, path, statusCode, customerId);
        this.responseBody = responseBody;
    }

    public ServiceName getServiceName() {
        return serviceName;
    }

    public String getPath() {
        return path;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getResponseBody() {
        return responseBody;
    }

    public void setResponseBody(String responseBody) {
        this.responseBody = responseBody;
    }
}
