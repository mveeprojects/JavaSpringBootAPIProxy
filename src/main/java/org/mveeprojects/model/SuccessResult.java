package org.mveeprojects.model;

import org.mveeprojects.config.ServiceName;

public class SuccessResult extends HttpResult {
    public SuccessResult(ServiceName serviceName, String path, int statusCode, String id, String body) {
        super(serviceName, path, statusCode, id, body);
    }
}
