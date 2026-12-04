# Java Spring Boot API Proxy (Auxilium) — Slack app

---

Stateless Slack app that calls a series of external REST APIs and posts the results back to the user in a Slack thread.

This `slack-app` branch replaces the Thymeleaf UI on `main` with a Slack Socket Mode app, based on a stripped-back version of the Auxilium architecture. It calls the same example downstreams (customer info and customer history, mocked by Wiremock). It has no channel or environment configuration and is put together purely to run locally in Docker.

---

## Table of Contents

* [Tech Stack](#tech-stack).
* [How it works](#how-it-works).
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

1. A user @mentions the bot in any channel it has been invited to.
2. With no customer ID, the bot posts a **Begin query** button in that channel. Clicking it opens a modal asking for a customer ID.
3. With a customer ID (`@Auxilium abc`) or on modal submit, the bot posts a query message to the channel.
4. The app calls each downstream API (`customer/info`, `customer/history`) and posts one threaded reply per API. Sensitive fields (`email`, `phone`) are obfuscated first.
5. A fresh **Begin query** button is posted so it stays at the bottom of the channel.

Socket Mode means the app opens an outbound websocket to Slack, so no public URL or ingress is needed to run it locally.

Key classes:
* `slack/CustomerSummaryHandler` — handles app mentions, the button click, and the modal submission.
* `services/ProxyService` — calls the downstream APIs and classifies each response (2xx/3xx success, 4xx client error, 5xx server error, otherwise unknown).
* `services/SlackService` / `services/SlackMessageFormatter` — post to Slack and build the Block Kit messages.
* `controllers/HealthServer` — `GET /health` on a JDK `HttpServer`.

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

* `@Auxilium` — posts the **Begin query** button; click it and enter a customer ID (e.g. `abc`).
* `@Auxilium abc` — runs the query for customer `abc` straight away.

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
