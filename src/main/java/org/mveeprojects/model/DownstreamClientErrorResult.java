package org.mveeprojects.model;

import org.mveeprojects.config.ServiceName;

public class DownstreamClientErrorResult extends HttpResult {
    public DownstreamClientErrorResult(ServiceName serviceName, String path, int statusCode, String id) {
        super(serviceName, path, statusCode, id);
    }
}
