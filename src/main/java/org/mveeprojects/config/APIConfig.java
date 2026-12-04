package org.mveeprojects.config;

/**
 * @param path        appended with "/{id}", or containing a single {@code %s} where the id goes
 * @param queryString optional, without the leading "?"
 * @param username    optional; basic auth is only sent when set
 */
public record APIConfig(ServiceName serviceName, String hostname, String path, String queryString,
                        String username, String password) {
}
