package org.mveeprojects.services;

import com.slack.api.model.block.LayoutBlock;
import com.slack.api.model.block.SectionBlock;
import com.slack.api.model.view.View;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.mveeprojects.CommonTestUtils;
import org.mveeprojects.model.DownstreamClientErrorResult;
import org.mveeprojects.model.SuccessResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mveeprojects.config.ServiceName.INFO;

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class SlackMessageFormatterTest implements CommonTestUtils {

    @Test
    void buildModal_carries_channel_as_private_metadata() {
        View modal = SlackMessageFormatter.buildModal("C123");
        assertThat(modal.getPrivateMetadata()).isEqualTo("C123");
        assertThat(modal.getCallbackId()).isEqualTo(SlackMessageFormatter.MODAL_CALLBACK_ID);
    }

    @Test
    void formatSingleResult_success_includes_response_body() {
        String text = sectionText(SlackMessageFormatter.formatSingleResult(new SuccessResult(INFO, path, 200, id, "{\"name\":\"Mark\"}")));
        assertThat(text).contains("✅ INFO").contains("200").contains("\"name\":\"Mark\"");
    }

    @Test
    void formatSingleResult_client_error_includes_status() {
        String text = sectionText(SlackMessageFormatter.formatSingleResult(new DownstreamClientErrorResult(INFO, path, 404, id)));
        assertThat(text).contains("⚠️ INFO").contains("404");
    }

    @Test
    void truncate_caps_long_bodies() {
        String truncated = SlackMessageFormatter.truncate("x".repeat(5000));
        assertThat(truncated).hasSizeLessThan(3000).endsWith("(truncated)");
    }

    private static String sectionText(List<LayoutBlock> blocks) {
        StringBuilder sb = new StringBuilder();
        blocks.stream()
                .filter(SectionBlock.class::isInstance)
                .forEach(b -> sb.append(((SectionBlock) b).getText().getText()).append('\n'));
        return sb.toString();
    }
}
