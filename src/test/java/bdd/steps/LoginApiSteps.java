package bdd.steps;

import api.model.request.CreateUserRequest;
import api.model.response.CreateUserResponse;
import bdd.hooks.CucumberHooks;
import framework.config.ConfigManager;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.assertj.core.api.SoftAssertions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class LoginApiSteps {

    private String username;
    private String password;

    @Given("configured API login credentials")
    public void configuredApiLoginCredentials() {
        username = ConfigManager.get("login.username");
        password = ConfigManager.get("login.password");
    }

    @Given("a new API user with balance {long} cents")
    public void newApiUserWithBalance(long balance) {
        CreateUserRequest request = new CreateUserRequest(balance);
        CreateUserResponse response = CucumberHooks.api.createUser(request);
        assertThat(response.getStatusCode()).as("new API user creation status").isEqualTo(201);
        username = request.getUsername();
        password = request.getPassword();
    }

    @Given("unknown API login credentials")
    public void unknownApiLoginCredentials() {
        username = "unknown-user-" + UUID.randomUUID();
        password = "invalid-password";
    }

    @Given("configured API login credentials with an incorrect password")
    public void configuredApiLoginCredentialsWithIncorrectPassword() {
        username = ConfigManager.get("login.username");
        password = "invalid-password";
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

    @Then("the API response contains the expected username")
    public void apiResponseContainsExpectedUsername() {
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(CucumberHooks.api.getLoginResponse().getUser().getUsername())
              .as("Username")
              .isEqualTo(username);
        softly.assertThat(CucumberHooks.api.getLoginResponse().getUser().getPassword())
              .as("Password")
              .isNotNull();
        softly.assertAll();
    }

    @Then("the API response contains the user balance {int}")
    public void apiResponseContainsUserBalance(int expectedBalance) {
        assertEquals(expectedBalance,
                CucumberHooks.api.getLoginResponse().getUser().getBalance(),
                "Incorrect balance returned");
    }

    @When("the client calls list bank accounts API")
    public void clientCallsListBankAccountsApi() {
        CucumberHooks.api.setListBankAccountResponse(
                CucumberHooks.api.listBankAccounts()
        );
    }

    @Then("the bank accounts response contains bank accounts data")
    public void bankAccountsResponseContainsBankAccountsData() {
        assertNotNull(CucumberHooks.api.getListBankAccountResponse(),
                "Bank accounts response should not be null");
        assertNotNull(CucumberHooks.api.getListBankAccountResponse().getData(),
                "Bank accounts response data should not be null");
        assertNotNull(CucumberHooks.api.getListBankAccountResponse().getData().getListBankAccount(),
                "Bank accounts list should not be null");
    }

    @Then("the API login response contains no user")
    public void apiLoginResponseContainsNoUser() {
        assertThat(CucumberHooks.api.getLoginResponse().getUser())
                .as("User returned for invalid credentials")
                .isNull();
    }
}