package org.mveeprojects.model;

import org.mveeprojects.config.ServiceName;

public class BadRequestErrorResult extends HttpResult {
    public BadRequestErrorResult(ServiceName serviceName, String path, String id, String reason) {
        super(serviceName, path, 400, id, String.format("{\n\"error\":\"%1$s\"\n}", reason));
    }
}
