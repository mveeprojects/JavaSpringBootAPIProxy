package org.mveeprojects.slack;

import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class CustomerSummaryHandlerTest {

    @Test
    void extractCustomerId_returns_first_word_after_mention() {
        assertThat(CustomerSummaryHandler.extractCustomerId("<@U123> abc")).contains("abc");
        assertThat(CustomerSummaryHandler.extractCustomerId("<@U123>   abc   please")).contains("abc");
    }

    @Test
    void extractCustomerId_empty_when_only_mentioned() {
        assertThat(CustomerSummaryHandler.extractCustomerId("<@U123>")).isEmpty();
        assertThat(CustomerSummaryHandler.extractCustomerId("  <@U123>  ")).isEmpty();
        assertThat(CustomerSummaryHandler.extractCustomerId(null)).isEmpty();
    }
}
