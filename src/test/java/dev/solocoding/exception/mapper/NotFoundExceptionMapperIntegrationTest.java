package dev.solocoding.exception.mapper;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.CoreMatchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.ws.rs.core.Response.Status;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;

import dev.solocoding.conftest.MongoDbContainer;
import dev.solocoding.exception.ServiceExceptionEnum;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.config.RestAssuredConfig;
import io.restassured.path.json.JsonPath;

@QuarkusTest
@QuarkusTestResource(MongoDbContainer.class)
class NotFoundExceptionMapperIntegrationTest {

    @ConfigProperty(name = "shorterurl.config.home")
    String home;

    @Test
    // AC-1.1, AC-1.2
    void shouldReturn404ForRobotsTxtWhenPathUnmatched() {
        given()
                .get("/robots.txt")
                .then()
                .statusCode(Status.NOT_FOUND.getStatusCode())
                .body("code", equalTo(ServiceExceptionEnum.URL_NOT_FOUND.getCode()))
                .body("name", not(equalTo(ServiceExceptionEnum.INTERNAL_ERROR.name())))
                .body("description", equalTo(ServiceExceptionEnum.URL_NOT_FOUND.getDescription()));
    }

    @Test
    // AC-1.3
    void shouldReturnOnlyApiErrorFieldsWhenPathUnmatched() {
        String body = given()
                .get("/robots.txt")
                .then()
                .statusCode(Status.NOT_FOUND.getStatusCode())
                .extract()
                .asString();

        Map<String, ?> payload = JsonPath.from(body).getMap("$");
        assertEquals(Set.of("code", "name", "description"), payload.keySet());
        assertTrue(payload.values().stream().noneMatch(value -> value instanceof Map || value instanceof List));
    }

    @Test
    // AC-1.4
    void shouldReturn404ForOtherUnmatchedPathWhenPathUnmatched() {
        given()
                .get("/no-such-path-0005")
                .then()
                .statusCode(Status.NOT_FOUND.getStatusCode())
                .body("code", equalTo(ServiceExceptionEnum.URL_NOT_FOUND.getCode()))
                .body("name", equalTo(ServiceExceptionEnum.URL_NOT_FOUND.name()))
                .body("description", equalTo(ServiceExceptionEnum.URL_NOT_FOUND.getDescription()));
    }

    @Test
    // AC-1.5
    void shouldKeepNormalRedirectWhenExistingRouteMatched() {
        given()
                .config(RestAssured.config().redirect(RestAssuredConfig.config().getRedirectConfig().followRedirects(false)))
                .get("/")
                .then()
                .statusCode(Status.TEMPORARY_REDIRECT.getStatusCode())
                .header("Location", equalTo(home));
    }

    @Test
    // AC-1.5
    void shouldKeepGenericFaultHandlingWhenExistingRouteThrows() {
        given()
                .get("/fault-probe-0005")
                .then()
                .statusCode(Status.INTERNAL_SERVER_ERROR.getStatusCode())
                .body("code", equalTo(ServiceExceptionEnum.INTERNAL_ERROR.getCode()))
                .body("name", equalTo(ServiceExceptionEnum.INTERNAL_ERROR.name()))
                .body("description", equalTo(ServiceExceptionEnum.INTERNAL_ERROR.getDescription()));
    }
}
