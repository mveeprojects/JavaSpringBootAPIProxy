# Java Spring Boot API Proxy (Auxilium).

---

Stateless UI/Proxy application used to call a series of external REST APIs and present the result back to the user.

![high-level-architecture-diagram](images/readme/highlevelarchitecture.png)

---

## Table of Contents

* [Tech Stack](#tech-stack).
* [Running the application](#running-the-application).
* [Application Endpoints](#application-endpoints).
* [Configuration](#configuration).
* [Wiremock Endpoints](#wiremock-endpoints).
* [Milestones](#milestones).
  * [MVP1](#mvp1).
  * [MVP2](#mvp2).
  * [MVP3](#mvp3).
* [Sources](#sources).

---

## Tech stack
* Java 25
* Gradle 9
* Spring Boot 4
* Thymeleaf
* Jackson 3
* Docker
* Wiremock

---

## Running the application

**Docker Compose**

An executable script has been written for convenience, run `./startup.sh` from the root of the project to stop and start the application and wiremock.

A useful command to keep an eye on running docker containers `watch -n1 'docker ps -a --format "table {{.ID}}\t{{.Names}}\t{{.Ports}}\t{{.Status}}"'`.

Once running, the app will be available at localhost on port 80, wiremock will be available on port 8080.

To shut everything down without re-running, just run `docker-compose down`.

---

## Application Endpoints

**Customer Summary Frontend (index.html):**

The default search view of index.html is loaded by accessing http://localhost:80/ (http://localhost/).

Entering a customer id into the search box and clicking search adds the path and query param as shown below.

Example call with `customer_id` "abc" -> http://localhost/customer/summary?search=abc.

Each downstream API's response is shown with its status: 2xx/3xx as success, 4xx as a client error, 5xx as a server error, and no response as unknown. Fields whose names contain `email` or `phone` are masked at any depth before being displayed.

---

## Configuration

Each downstream API (`ServiceName` `INFO` / `HISTORY`) is configured in [application.properties](src/main/resources/application.properties):

| Property | Env var override | Notes |
|----------|------------------|-------|
| `infoapi.host` / `historyapi.host` | `INFO_API_HOST` / `HISTORY_API_HOST` | Scheme, host and port; defaults to `http://wiremock:8080` |
| `*.path` | | Appended with `/{id}`, or may contain a single `%s` where the id goes |
| `*.query` | | Optional query string, without the leading `?` |
| `*.username` / `*.password` | `INFO_API_USERNAME`, `INFO_API_PASSWORD`, … | Optional; basic auth is only sent when a username is set |
| `obfuscation.keywords` | | Comma-separated field names to mask |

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

## Milestones

---

### MVP1

**Initial Setup & Deployment:**
* [x] Run dockerised wiremock instance with mocked JSON response of an external REST API.
* [x] Run the application and wiremock together in docker-compose.

**Backend:**
* [x] Add code to call the external API and send the JSON to the frontend.
* [x] Render JSON of external API in "pretty print".
* [x] Handle errors gracefully (404 etc.).
* [x] Add email to external API response JSON and obfuscate before sending in response to the frontend.

**Frontend:**
* [ ] Create a simple UI using Thymeleaf.
  * [x] Form and button for inputting criteria to search by.
  * [ ] UI needs to be a bit prettier.

**Config:**
* [x] Move hardcoded references to wiremock url etc. and setup overridable config.

**Testing:**
* [x] Look into the best unit testing framework to use for Java/Spring.
* [x] Implement testing for the backend (JUnit).
  * [x] Refactor code to make testing more granular where possible.
* [ ] Implement testing for the frontend (HTMLUnit).
* [x] Ensure that `startup.sh` fails gracefully when the build fails (due to test failures etc.).

---

### MVP2

**Config:**
* [x] Add overridable basic auth config for external API calls.
  * [ ] Consider how best to check and handle errors in config.

**Backend:**
* [x] Call external APIs with basic auth.

**Frontend:**
* [ ] JSON could be collapsable (default as collapsed).
* [ ] Add equivalent curl (without auth) to the UI.

---

### MVP3

**Security:**
* [ ] SAML/SSO integration.
* [ ] User/group-specific access permissions.
* [ ] Authentication & authorisation error handling.

---

## Sources
* mveeprojects.wordpress
  * [Good Thymes with Spring Boot](https://mveeprojects.wordpress.com/2017/11/11/good-thymes-with-spring-boot/).
* Spring.io
  * [Spring Boot getting started guide](https://spring.io/guides/gs/spring-boot).
  * [Spring Boot Gradle Plugin Reference Guide](https://docs.spring.io/spring-boot/docs/current/gradle-plugin/reference/htmlsingle/).
  * [Spring Boot Docker](https://spring.io/guides/topicals/spring-boot-docker).
  * [HtmlUnit Integration](https://docs.spring.io/spring-framework/reference/testing/spring-mvc-test-framework/server-htmlunit.html).
* ThymeLeaf.org
  * [Tutorial: Thymeleaf + Spring](https://www.thymeleaf.org/doc/tutorials/2.1/thymeleafspring.html#creating-a-form).
* W3 Schools
  * [HTML Tables](https://www.w3schools.com/html/html_tables.asp).
* Baeldung
  * [Java HTTP Client](https://www.baeldung.com/java-9-http-client).
  * [Removing JSON Elements With Jackson](https://www.baeldung.com/java-jackson-remove-json-elements).
  * [Add CSS and JS to Thymeleaf](https://www.baeldung.com/spring-thymeleaf-css-js).
  * [Display Image With Thymeleaf](https://www.baeldung.com/java-thymeleaf-image).
* Testing
  * [Testing the Web Layer](https://spring.io/guides/gs/testing-web).
  * [SO: How do you assert that a certain exception is thrown in JUnit tests?](https://stackoverflow.com/questions/156503/how-do-you-assert-that-a-certain-exception-is-thrown-in-junit-tests/2935935#2935935).
  * [SO: Best way to test Thymeleaf form / Spring MVC Controller interaction](https://stackoverflow.com/questions/24171876/best-way-to-test-thymeleaf-form-spring-mvc-controller-interaction).
    * [petrikainulainen.net: Integration Testing of Spring MVC Applications: Forms](https://www.petrikainulainen.net/programming/spring-framework/integration-testing-of-spring-mvc-applications-forms/).
* Adobe
  * [Free logo maker](https://new.express.adobe.com/tools/logo-maker?%24web_only=true&_branch_match_id=1230855816239834151&_branch_referrer=H4sIAAAAAAAAA8soKSkottLXT0zJT0otLkgsyi7ILy7RLU9N0kssKNDLyczL1k%2FVd05LDfcMD%2FIw9UgCAI8wjcoxAAAA).
* Miscellaneous
  * [SO: Keeping JSON whitepaces (pretty printing) in Thymeleaf](https://stackoverflow.com/questions/62822117/displaying-pretty-printed-json-from-variable-with-java-spring-boot-thymeleaf).
  * [SO: Create JSON object using Jackson in Java](https://stackoverflow.com/questions/40967921/create-json-object-using-jackson-in-java).
  * [SO: Search (via text field and button) in Spring MVC, CrudRepository, Thymeleaf](https://stackoverflow.com/questions/41314724/search-via-text-field-and-button-in-spring-mvc-crudrepository-thymeleaf).
  * [YouTube: Spring Security - Lesson 22 - Implementing Single Sign On (SSO)](https://www.youtube.com/watch?v=ApEVbx4Sz_k).
  * [SO: What's the difference between implementation, api and compile in Gradle?](https://stackoverflow.com/a/44493379/3059314).

---
