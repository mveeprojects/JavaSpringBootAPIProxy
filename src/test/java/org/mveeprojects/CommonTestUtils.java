package org.mveeprojects;

import org.mveeprojects.config.APIConfig;
import org.mveeprojects.config.DownstreamConfig;

import java.util.List;

import static org.mveeprojects.config.ServiceName.HISTORY;
import static org.mveeprojects.config.ServiceName.INFO;

public interface CommonTestUtils {

    String id = "abc";
    String path = "/customer/info/" + id;
    String body = "{\n" +
            "\"customer_id\" : \"abc\",\n" +
            "\"name\" : \"Mark\",\n" +
            "\"contact_info\" : {\n" +
            "\t\"email\" : \"mark@mveeprojects.com\",\n" +
            "\t\"phone\" : \"1234\"\n" +
            "}\n" +
            "}";

    static DownstreamConfig downstreamConfig(String host) {
        return downstreamConfig(
                new APIConfig(INFO, host, "customer/info", "", "", ""),
                new APIConfig(HISTORY, host, "customer/history", "", "", ""));
    }

    static DownstreamConfig downstreamConfig(APIConfig info, APIConfig history) {
        return new DownstreamConfig(info, history, List.of("email", "phone"));
    }
}
