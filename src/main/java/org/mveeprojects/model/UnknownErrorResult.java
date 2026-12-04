package org.mveeprojects.model;

import org.mveeprojects.config.ServiceName;

public class UnknownErrorResult extends HttpResult {
    public UnknownErrorResult(ServiceName serviceName, String path, int statusCode, String id) {
        super(serviceName, path, statusCode, id);
    }
}
