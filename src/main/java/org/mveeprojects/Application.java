package org.mveeprojects;

import com.slack.api.bolt.socket_mode.SocketModeApp;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class Application {

    private static final Logger logger = LoggerFactory.getLogger(Application.class);

    @Autowired(required = false)
    private SocketModeApp socketModeApp;

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @Bean
    public CommandLineRunner startSlackApp() {
        return args -> {
            if (socketModeApp == null) {
                logger.warn("SLACK_BOT_TOKEN / SLACK_APP_TOKEN not set - running without Slack (see README).");
                return;
            }
            try {
                socketModeApp.startAsync();
                logger.info("Slack Socket Mode app started - @mention the bot in a channel it has been invited to for the Begin query button.");
            } catch (Exception e) {
                logger.error("Failed to start Slack Socket Mode app - check SLACK_BOT_TOKEN and SLACK_APP_TOKEN.", e);
            }
        };
    }
}
