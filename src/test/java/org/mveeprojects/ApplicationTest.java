package org.mveeprojects;

import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.mveeprojects.slack.CustomerSummaryHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {"server.port=0", "slack.bot.token=", "slack.app.token="})
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class ApplicationTest {

    @Autowired
    CustomerSummaryHandler customerSummaryHandler;

    @Test
    void context_loads_without_slack_tokens() {
        assertThat(customerSummaryHandler).isNotNull();
    }
}
