package api.tests;

import java.io.IOException;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;

import api.base.BaseApiTest;
import framework.apiConfigs.HttpStatus;

@Tag("integration")
public class ApiSecurityTests extends BaseApiTest {
    private APIRequestContext anonymousRequest;

    @BeforeEach
    void createAnonymousRequestContext() {
        String baseUrl = System.getenv().getOrDefault(
                "API_BASE_URL", "http://localhost:3001"
        );
        anonymousRequest = playwright.request().newContext(
                new APIRequest.NewContextOptions()
                        .setBaseURL(baseUrl)
                        .setExtraHTTPHeaders(Map.of(
                                "Accept", "application/json",
                                "Content-Type", "application/json"
                        ))
        );
    }

    @AfterEach
    void disposeAnonymousRequestContext() {
        if (anonymousRequest != null) {
            anonymousRequest.dispose();
            anonymousRequest = null;
        }
    }

    @Tag("API-Tests")
    @Test
    void rejectsUnauthenticatedUserList() throws IOException {
        assertUnauthorized(anonymousRequest.get("/users"), "GET /users");
    }

    @Tag("API-Tests")
    @Test
    void rejectsUnauthenticatedUserSearch() throws IOException {
        assertUnauthorized(
                anonymousRequest.get("/users/search?q=security-test"),
                "GET /users/search"
        );
    }

    @Tag("API-Tests")
    @Test
    void rejectsUnauthenticatedTransactionList() throws IOException {
        assertUnauthorized(anonymousRequest.get("/transactions"), "GET /transactions");
    }

    @Tag("API-Tests")
    @Test
    void rejectsUnauthenticatedTransactionCreation() throws IOException {
        APIResponse response = anonymousRequest.post(
                "/transactions",
                RequestOptions.create().setData("{}")
        );
        assertUnauthorized(response, "POST /transactions");
    }

    @Tag("API-Tests")
    @Test
    void rejectsUnauthenticatedNotificationList() throws IOException {
        assertUnauthorized(anonymousRequest.get("/notifications"), "GET /notifications");
    }

    private void assertUnauthorized(APIResponse response, String endpoint) throws IOException {
        try {
            assertEquals(
                    HttpStatus.UNAUTHORIZED.getCode(),
                    response.status(),
                    "Unauthenticated request to " + endpoint + " should be rejected"
            );
            JsonNode responseBody = new ObjectMapper().readTree(response.text());
            assertEquals(
                    "Unauthorized",
                    responseBody.path("error").asText(),
                    "Unauthenticated request to " + endpoint + " should return an unauthorized error"
            );
        } finally {
            response.dispose();
        }
    }
}
