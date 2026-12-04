package org.mveeprojects.slack;

import com.slack.api.bolt.App;
import com.slack.api.bolt.context.builtin.ActionContext;
import com.slack.api.bolt.context.builtin.EventContext;
import com.slack.api.bolt.context.builtin.ViewSubmissionContext;
import com.slack.api.bolt.request.builtin.BlockActionRequest;
import com.slack.api.bolt.request.builtin.ViewSubmissionRequest;
import com.slack.api.bolt.response.Response;
import com.slack.api.app_backend.events.payload.EventsApiPayload;
import com.slack.api.model.event.AppMentionEvent;
import com.slack.api.model.view.ViewState;
import jakarta.annotation.PostConstruct;
import org.mveeprojects.services.ProxyService;
import org.mveeprojects.services.SlackMessageFormatter;
import org.mveeprojects.services.SlackService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;

/**
 * Entry point for all user interaction from Slack. The app has no configured channel; it responds in
 * whichever channel it is @mentioned in:
 * <ul>
 *   <li>{@code @Auxilium} — posts the "Begin query" button, which opens a modal asking for a customer ID</li>
 *   <li>{@code @Auxilium <customerId>} — runs the query straight away</li>
 * </ul>
 * Either way a query message is posted to the channel and each downstream result is posted to its thread.
 */
@Component
public class CustomerSummaryHandler {

    private static final Logger logger = LoggerFactory.getLogger(CustomerSummaryHandler.class);

    private final App slackApp;
    private final ProxyService proxyService;
    private final SlackService slackService;
    private final Executor queryExecutor;

    public CustomerSummaryHandler(@Autowired(required = false) App slackApp,
                                  ProxyService proxyService,
                                  SlackService slackService,
                                  @Qualifier("queryExecutor") Executor queryExecutor) {
        this.slackApp = slackApp;
        this.proxyService = proxyService;
        this.slackService = slackService;
        this.queryExecutor = queryExecutor;
    }

    @PostConstruct
    public void register() {
        if (slackApp == null) {
            logger.info("Slack app not configured, skipping handler registration");
            return;
        }
        slackApp.event(AppMentionEvent.class, this::handleAppMention);
        slackApp.blockAction(SlackMessageFormatter.BEGIN_QUERY_ACTION_ID, this::handleButtonClick);
        slackApp.viewSubmission(SlackMessageFormatter.MODAL_CALLBACK_ID, this::handleModalSubmission);
        logger.info("Customer summary handlers registered");
    }

    private Response handleAppMention(EventsApiPayload<AppMentionEvent> payload, EventContext ctx) {
        AppMentionEvent event = payload.getEvent();
        String channel = event.getChannel();
        Optional<String> customerId = extractCustomerId(event.getText());

        queryExecutor.execute(() -> customerId.ifPresentOrElse(
                id -> runQuery(channel, event.getUser(), id),
                () -> slackService.postButtonMessage(channel)));

        return ctx.ack();
    }

    private Response handleButtonClick(BlockActionRequest req, ActionContext ctx) {
        try {
            String channel = req.getPayload().getChannel().getId();
            ctx.client().viewsOpen(r -> r
                    .triggerId(req.getPayload().getTriggerId())
                    .view(SlackMessageFormatter.buildModal(channel)));
        } catch (Exception e) {
            logger.error("Error opening customer summary modal", e);
        }
        return ctx.ack();
    }

    private Response handleModalSubmission(ViewSubmissionRequest req, ViewSubmissionContext ctx) {
        String channel = req.getPayload().getView().getPrivateMetadata();
        String userId = req.getPayload().getUser().getId();
        String customerId = getInputValue(req.getPayload().getView().getState().getValues()).trim();

        queryExecutor.execute(() -> runQuery(channel, userId, customerId));

        return ctx.ack();
    }

    private void runQuery(String channel, String userId, String customerId) {
        logger.info("Query by {} for customer {} in {}", userId, customerId, channel);

        Optional<String> threadTs = slackService.postQueryMessage(channel, userId, customerId);
        if (threadTs.isEmpty()) {
            return;
        }

        try {
            slackService.postResultsToThread(channel, threadTs.get(), proxyService.callDownstreamAPIs(customerId));
        } catch (Exception e) {
            // Keep internal details (hosts, stack traces) out of the thread; they're in the logs.
            logger.error("Error executing query for customer {}", customerId, e);
            slackService.postErrorToThread(channel, threadTs.get(),
                    "Failed to fetch the customer summary due to an unexpected error.");
        }
        slackService.postButtonMessage(channel);
    }

    /**
     * Strips the leading bot mention(s) from app_mention text and returns the first remaining word,
     * e.g. {@code "<@U123> abc"} -> {@code "abc"}; empty if nothing follows the mention.
     */
    static Optional<String> extractCustomerId(String text) {
        if (text == null) {
            return Optional.empty();
        }
        String remainder = text.replaceAll("<@[^>]+>", " ").trim();
        if (remainder.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(remainder.split("\\s+")[0]);
    }

    private static String getInputValue(Map<String, Map<String, ViewState.Value>> stateValues) {
        ViewState.Value value = stateValues
                .get(SlackMessageFormatter.CUSTOMER_ID_BLOCK)
                .get(SlackMessageFormatter.CUSTOMER_ID_ACTION);
        return value.getValue() == null ? "" : value.getValue();
    }
}
