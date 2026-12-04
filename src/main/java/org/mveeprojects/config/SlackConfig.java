package org.mveeprojects.config;

import com.slack.api.bolt.App;
import com.slack.api.bolt.AppConfig;
import com.slack.api.bolt.socket_mode.SocketModeApp;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Builds the Slack Bolt app and its Socket Mode connection. Both beans resolve to null when the
 * tokens are not set, so the app still starts (health endpoint only) without Slack credentials.
 */
@Configuration
public class SlackConfig {

    @Value("${slack.bot.token:}")
    private String botToken;

    @Value("${slack.app.token:}")
    private String appToken;

    @Bean
    public App slackApp() {
        if (botToken.isBlank() || appToken.isBlank()) {
            return null;
        }
        return new App(AppConfig.builder().singleTeamBotToken(botToken).build());
    }

    @Bean
    public SocketModeApp socketModeApp(@Autowired(required = false) App app) throws Exception {
        if (app == null) {
            return null;
        }
        return new SocketModeApp(appToken, app);
    }
}
