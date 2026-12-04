package org.mveeprojects.services;

import com.slack.api.bolt.App;
import com.slack.api.methods.MethodsClient;
import com.slack.api.methods.SlackApiException;
import com.slack.api.methods.request.chat.ChatPostMessageRequest;
import com.slack.api.methods.response.chat.ChatPostMessageResponse;
import org.mveeprojects.model.HttpResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Thin wrapper over the Slack Bolt client for everything posted to a channel. Every method takes the
 * channel explicitly — the app has no configured channel and replies wherever it was invoked.
 */
@Service
public class SlackService {

    private static final Logger logger = LoggerFactory.getLogger(SlackService.class);

    private final App slackApp;

    public SlackService(@Autowired(required = false) App slackApp) {
        this.slackApp = slackApp;
    }

    public void postButtonMessage(String channel) {
        post(ChatPostMessageRequest.builder()
                .channel(channel)
                .text("Auxilium: Customer Summary")
                .blocks(SlackMessageFormatter.buildButtonBlocks())
                .build());
    }

    /**
     * @return the timestamp of the posted message (used as the thread for results), or empty if it failed
     */
    public Optional<String> postQueryMessage(String channel, String userId, String customerId) {
        return post(ChatPostMessageRequest.builder()
                .channel(channel)
                .text("Customer Summary Query for " + customerId)
                .blocks(SlackMessageFormatter.buildQueryBlocks(userId, customerId))
                .build());
    }

    public void postResultsToThread(String channel, String threadTs, List<HttpResult> results) {
        for (HttpResult result : results) {
            post(ChatPostMessageRequest.builder()
                    .channel(channel)
                    .threadTs(threadTs)
                    .text(result.getServiceName() + " results for: " + result.getCustomerId())
                    .blocks(SlackMessageFormatter.formatSingleResult(result))
                    .build());
        }
    }

    public void postErrorToThread(String channel, String threadTs, String errorMessage) {
        post(ChatPostMessageRequest.builder()
                .channel(channel)
                .threadTs(threadTs)
                .text("❌ Error: " + errorMessage)
                .build());
    }

    private Optional<String> post(ChatPostMessageRequest request) {
        if (slackApp == null) {
            logger.warn("Slack is not configured, skipping post to {}", request.getChannel());
            return Optional.empty();
        }
        try {
            MethodsClient client = slackApp.client();
            ChatPostMessageResponse response = client.chatPostMessage(request);
            if (!response.isOk()) {
                // not_in_channel / channel_not_found mean the bot hasn't been invited (/invite @Auxilium)
                logger.error("Failed to post to {}: {}", request.getChannel(), response.getError());
                return Optional.empty();
            }
            return Optional.ofNullable(response.getTs());
        } catch (IOException | SlackApiException e) {
            logger.error("Error posting to {}", request.getChannel(), e);
            return Optional.empty();
        }
    }
}
