package bdd.steps;

import bdd.hooks.CucumberHooks;
import framework.config.ConfigManager;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.assertj.core.api.SoftAssertions;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LoginApiSteps {

    private String username;
    private String password;

    @Given("configured API login credentials")
    public void configuredApiLoginCredentials() {
        username = ConfigManager.get("login.username");
        password = ConfigManager.get("login.password");
    }

    @When("the client calls login API")
    public void clientCallsLoginApi() {
        CucumberHooks.api.setLoginResponse(
                CucumberHooks.api.login(username, password)
        );
    }

    @Then("the API response status is {int}")
    public void apiResponseStatusIs(int expectedStatus) {
        assertEquals(expectedStatus,
                CucumberHooks.api.getLoginResponse().getStatusCode(),
                "Incorrect status code returned");
    }

    @Then("the API response contains the configured username")
    public void apiResponseContainsConfiguredUsername() {
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(CucumberHooks.api.getLoginResponse().getUser().getUsername())
              .as("Username")
              .isEqualTo(username);
        softly.assertThat(CucumberHooks.api.getLoginResponse().getUser().getPassword())
              .as("Password")
              .isNotNull();
        softly.assertAll();
    }
}