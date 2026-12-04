package org.mveeprojects.services;

import com.slack.api.model.block.LayoutBlock;
import com.slack.api.model.view.View;
import org.mveeprojects.model.*;

import java.util.ArrayList;
import java.util.List;

import static com.slack.api.model.block.Blocks.*;
import static com.slack.api.model.block.composition.BlockCompositions.markdownText;
import static com.slack.api.model.block.composition.BlockCompositions.plainText;
import static com.slack.api.model.block.element.BlockElements.button;
import static com.slack.api.model.block.element.BlockElements.plainTextInput;
import static com.slack.api.model.view.Views.*;

/**
 * Builds the Slack Block Kit payloads: the "Begin query" button, the customer summary modal, the
 * query header message and the per-API result messages. Pure formatting — no Slack API calls.
 */
public class SlackMessageFormatter {

    public static final String BEGIN_QUERY_ACTION_ID = "open_customer_summary_modal";
    public static final String MODAL_CALLBACK_ID = "customer_summary_modal";
    public static final String CUSTOMER_ID_BLOCK = "customer_id_block";
    public static final String CUSTOMER_ID_ACTION = "customer_id_input";

    /** Slack caps section text at 3000 chars; leave headroom for the label, fences and marker. */
    private static final int MAX_DISPLAY_RESPONSE_CHARS = 2950;

    public static List<LayoutBlock> buildButtonBlocks() {
        return List.of(
                header(h -> h.text(plainText("🔍 Auxilium: Customer Summary"))),
                section(s -> s.text(markdownText(
                        "Click the button below to look up a customer across the downstream APIs (info, history).\n\n" +
                                "Each query gets its own message, with results posted to its thread."))),
                actions(a -> a.elements(List.of(
                        button(b -> b
                                .text(plainText("Begin query"))
                                .actionId(BEGIN_QUERY_ACTION_ID)
                                .style("primary"))
                )))
        );
    }

    /**
     * @param channelId carried through the modal as private metadata, since view submissions don't
     *                  include the channel the button was clicked in
     */
    public static View buildModal(String channelId) {
        return view(v -> v
                .type("modal")
                .callbackId(MODAL_CALLBACK_ID)
                .privateMetadata(channelId)
                .title(viewTitle(t -> t.type("plain_text").text("Customer Summary")))
                .submit(viewSubmit(s -> s.type("plain_text").text("Submit")))
                .close(viewClose(c -> c.type("plain_text").text("Cancel")))
                .blocks(asBlocks(
                        input(i -> i
                                .blockId(CUSTOMER_ID_BLOCK)
                                .label(plainText("Customer ID"))
                                .element(plainTextInput(pti -> pti
                                        .actionId(CUSTOMER_ID_ACTION)
                                        .placeholder(plainText("e.g. abc")))))
                ))
        );
    }

    public static List<LayoutBlock> buildQueryBlocks(String userId, String customerId) {
        return List.of(
                header(h -> h.text(plainText("🔍 Auxilium: Query by Customer ID"))),
                section(s -> s.text(markdownText(
                        String.format("*Requested by:* <@%s>\n*Customer ID:* `%s`", userId, customerId)))),
                context(c -> c.elements(List.of(markdownText("⏳ Fetching data from downstream APIs..."))))
        );
    }

    public static List<LayoutBlock> formatSingleResult(HttpResult result) {
        List<LayoutBlock> blocks = new ArrayList<>();

        blocks.add(section(s -> s.text(markdownText(
                String.format("*%s %s* `%s`", statusEmoji(result), result.getServiceName(), result.getPath())))));

        String detail = switch (result) {
            case SuccessResult r -> String.format("*Status:* %d\n*Response:*\n```\n%s\n```",
                    r.getStatusCode(), truncate(r.getResponseBody()));
            case BadRequestErrorResult r -> String.format("*Error:* Bad Request\n*Response:* %s", r.getResponseBody());
            case DownstreamClientErrorResult r -> String.format("*Status:* %d (client error)", r.getStatusCode());
            case DownstreamServerErrorResult r -> String.format("*Status:* %d (server error)", r.getStatusCode());
            default -> "*Error:* downstream did not respond";
        };
        blocks.add(section(s -> s.text(markdownText(detail))));
        blocks.add(divider());

        return blocks;
    }

    private static String statusEmoji(HttpResult result) {
        return switch (result) {
            case SuccessResult ignored -> "✅";
            case DownstreamClientErrorResult ignored -> "⚠️";
            case BadRequestErrorResult ignored -> "⚠️";
            default -> "❌";
        };
    }

    static String truncate(String text) {
        if (text == null || text.length() <= MAX_DISPLAY_RESPONSE_CHARS) {
            return text;
        }
        return text.substring(0, MAX_DISPLAY_RESPONSE_CHARS) + "\n... (truncated)";
    }
}
