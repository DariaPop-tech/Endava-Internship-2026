package bdd.steps;

import bdd.hooks.CucumberHooks;
import com.google.gson.JsonParser;
import com.microsoft.playwright.APIResponse;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

public class ApiSecuritySteps {

    private APIResponse response;

    @Given("an anonymous API session")
    public void anonymousApiSession() {
    }

    @When("the anonymous client sends {word} to {string}")
    public void anonymousClientSendsRequest(String method, String path) {
        response = switch (method) {
            case "GET" -> CucumberHooks.api.anonymousGet(path);
            case "POST" -> CucumberHooks.api.anonymousPost(path, "{}");
            default -> throw new IllegalArgumentException("Unsupported anonymous HTTP method: " + method);
        };
    }

    @Then("the anonymous API response status is {int}")
    public void anonymousApiResponseStatusIs(int expectedStatus) {
        assertThat(response.status())
                .as("Unauthenticated response status")
                .isEqualTo(expectedStatus);
    }

    @Then("the anonymous API response error is {string}")
    public void anonymousApiResponseErrorIs(String expectedError) {
        assertThat(JsonParser.parseString(response.text())
                .getAsJsonObject()
                .get("error")
                .getAsString())
                .as("Unauthenticated response error")
                .isEqualTo(expectedError);
    }

    @After
    public void disposeResponse() {
        if (response != null) {
            response.dispose();
            response = null;
        }
    }
}
