package org.mveeprojects.model;

import org.mveeprojects.config.ServiceName;

public class DownstreamServerErrorResult extends HttpResult {
    public DownstreamServerErrorResult(ServiceName serviceName, String path, int statusCode, String id) {
        super(serviceName, path, statusCode, id);
    }
}
