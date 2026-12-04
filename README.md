# Java Spring Boot API Proxy (Auxilium) — Slack app

---

Stateless Slack app that calls a series of external REST APIs and posts the results back to the user in a Slack thread.

This `slack-app` branch replaces the Thymeleaf UI on `main` with a Slack Socket Mode app, based on a stripped-back version of the Auxilium architecture. It calls the same example downstreams (customer info and customer history, mocked by Wiremock). It has no channel or environment configuration and is put together purely to run locally in Docker.

---

## Branches

Both branches call the same downstream APIs; they differ only in the frontend users interact with.

| Branch | Frontend |
|--------|----------|
| [`main`](https://github.com/mveeprojects/JavaSpringBootAPIProxy/tree/main) | HTTP: a Thymeleaf web page, searched from the browser |
| [`slack-app`](https://github.com/mveeprojects/JavaSpringBootAPIProxy/tree/slack-app) (this branch) | Slack API: a Slack app (Socket Mode), queried via a button and modal in Slack |

---

## Table of Contents

* [Tech Stack](#tech-stack).
* [How it works](#how-it-works).
* [Auxilium Master–Slave architecture](#auxilium-masterslave-architecture).
* [Slack app setup](#slack-app-setup).
* [Running the application](#running-the-application).
* [Using it in Slack](#using-it-in-slack).
* [Health endpoint](#health-endpoint).
* [Wiremock Endpoints](#wiremock-endpoints).

---

## Tech stack
* Java 25
* Gradle 9
* Spring Boot 4 (no web/servlet stack — Socket Mode is outbound-only)
* Slack Bolt SDK (Socket Mode)
* Jackson 3
* Docker
* Wiremock

---

## How it works

1. The user clicks the **Begin query** button in the channel, which opens a modal asking for a customer ID.
2. On submit, the bot posts a query message to the channel.
3. The app calls each downstream API (`customer/info`, `customer/history`) and posts one threaded reply per API. Sensitive fields (`email`, `phone`) are obfuscated first.
4. A fresh **Begin query** button is posted so it stays at the bottom of the channel.

Because there's no channel configuration, the app doesn't know where to post the first button at startup. Mentioning `@Auxilium` in a channel posts it there; after that, users only interact via the button.

Socket Mode means the app opens an outbound websocket to Slack, so no public URL or ingress is needed to run it locally.

Key classes:
* `slack/CustomerSummaryHandler` — posts the button when mentioned, and handles the button click and the modal submission.
* `services/ProxyService` — calls the downstream APIs and classifies each response (2xx/3xx success, 4xx client error, 5xx server error, otherwise unknown).
* `services/SlackService` / `services/SlackMessageFormatter` — post to Slack and build the Block Kit messages.
* `controllers/HealthServer` — `GET /health` on a JDK `HttpServer`.

---

## Auxilium Master–Slave architecture

This branch is a single instance. The full Auxilium splits the same flow across a **Master** and one or more **Slaves**, so that one Slack UI can query downstreams in other environments/regions (each Slave runs where its downstreams are reachable).

Users only ever use the button and modal in the main channel. The Master and Slave are separate Slack bots that talk to each other by **@mentioning one another in a private bot-comm channel**, passing the request and results as JSON in the message text. That's what the at-mentions in Auxilium are for: the Slack Java SDK doesn't reliably deliver bot-to-bot DMs, but `app_mention` events work.

```mermaid
sequenceDiagram
    participant User
    participant Main as Main channel
    participant Master as Auxilium Master
    participant BotComm as Private bot-comm channel
    participant Slave as Auxilium Slave
    participant API as Downstream APIs

    User->>Main: Begin query button + modal
    Main->>Master: Modal submission
    Master->>Master: Which environment handles this request?

    alt Master's own environment
        Master->>API: Call each API
        API-->>Master: Responses
    else Another environment
        Master->>BotComm: @Slave {request JSON}
        BotComm->>Slave: app_mention
        Slave->>API: Call each API
        API-->>Slave: Responses
        Slave->>BotComm: @Master {results JSON}
        BotComm->>Master: app_mention
    end

    Master->>Main: Post results to the query's thread
```

The Master decides per request, based on the environment selected in the modal: requests for its own environment are handled locally, and anything else is passed to the Slave that owns that environment. Downstream APIs means whichever environment's APIs are being called.

In this branch the Master and Slave collapse into one app that calls the downstreams itself, so there's no bot-comm channel and no bot-to-bot mentions.

---

## Slack app setup

1. Go to https://api.slack.com/apps → **Create New App** → **From an app manifest**, pick your workspace and paste in [slack-manifest.json](./slack-manifest.json).
2. **Basic Information → App-Level Tokens** → generate a token with the `connections:write` scope. This is your `SLACK_APP_TOKEN` (`xapp-...`).
3. **OAuth & Permissions → Install to Workspace**. The **Bot User OAuth Token** is your `SLACK_BOT_TOKEN` (`xoxb-...`).
4. `cp .env.example .env` and fill in both tokens. `.env` is git-ignored; never commit token values.
5. In Slack, `/invite @Auxilium` to whichever channel(s) you want to use it in.

---

## Running the application

**Docker Compose**

Run `./startup.sh` from the root of the project to run the tests, build the JAR and (re)start the application and Wiremock.

A useful command to keep an eye on running docker containers `watch -n1 'docker ps -a --format "table {{.ID}}\t{{.Names}}\t{{.Ports}}\t{{.Status}}"'`.

Follow the app logs with `docker-compose logs -f application`.

To shut everything down without re-running, just run `docker-compose down`.

Without a `.env` (or with blank tokens) the app still starts and serves `/health`, it just doesn't connect to Slack.

---

## Using it in Slack

1. Post the button once: mention `@Auxilium` in a channel it has been invited to.
2. Click **Begin query** and enter a customer ID (e.g. `abc`).
3. Results appear in the thread of the query message, and a new button is posted below.

Customer `abc` is mocked for both APIs; any other ID returns a 404 from Wiremock, which is shown as a client error in the thread.

---

## Health endpoint

* http://localhost/health

Returns `200` with `"status":"UP"` when Slack is connected (or not configured), and `503` with `"status":"DEGRADED"` when Slack is configured but the Socket Mode connection is down (it auto-reconnects).

---

## Wiremock Endpoints

Mappings are stored as JSON under the [wiremock/mappings](./wiremock/mappings) directory.

* View all mappings
  * http://localhost:8080/__admin/mappings
* API for customer account information; customer_id, name, etc. (customer_id "abc")
  * http://localhost:8080/customer/info/abc
* API for info on history of books borrowed by a given customer (customer_id "abc")
  * http://localhost:8080/customer/history/abc

---

## Sources
* Slack
  * [Bolt for Java](https://tools.slack.dev/java-slack-sdk/guides/bolt-basics).
  * [Socket Mode](https://tools.slack.dev/java-slack-sdk/guides/socket-mode).
  * [App manifests](https://api.slack.com/reference/manifests).
* Spring.io
  * [Spring Boot getting started guide](https://spring.io/guides/gs/spring-boot).
  * [Spring Boot Docker](https://spring.io/guides/topicals/spring-boot-docker).
* Baeldung
  * [Java HTTP Client](https://www.baeldung.com/java-9-http-client).
