package bdd.steps;

import api.model.request.CreateUserRequest;
import api.model.request.UpdateUserRequest;
import api.model.response.CreateUserResponse;
import api.model.response.LoginResponse;
import api.model.response.User;
import bdd.hooks.CucumberHooks;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import framework.sqlDatabase.support.DualDatabase;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.assertj.core.api.SoftAssertions;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class ApiUserSteps {

    private CreateUserRequest request;
    private CreateUserResponse createResponse;
    private LoginResponse loginResponse;
    private CreateUserRequest secondRequest;
    private CreateUserResponse secondResponse;
    private int updateStatus;
    private String originalPrivacyLevel;

    @Given("a new API user account request")
    public void newApiUserRequest() {
        request = new CreateUserRequest();
    }

    @Given("an API user request missing required fields")
    public void apiUserRequestMissingRequiredFields() {
        request = new CreateUserRequest();
        request.setFirstName(null);
        request.setLastName(null);
        request.setPassword(null);
        request.setBalance(null);
    }

    @Given("a new API user account request with a malformed email")
    public void newApiUserRequestWithMalformedEmail() {
        request = new CreateUserRequest();
        request.setEmail("invalid-email");
    }

    @Given("a created API user account logged in")
    public void createdApiUserAccountLoggedIn() {
        request = new CreateUserRequest();
        createResponse = CucumberHooks.api.createUser(request);
        assertThat(createResponse.getStatusCode()).as("create user status").isEqualTo(201);
        loginCreatedUser();
        originalPrivacyLevel = loginResponse.getUser().getDefaultPrivacyLevel();
    }

    @Given("an API user account request with first name {string} and last name {string}")
    public void apiUserRequestWithNames(String firstName, String lastName) {
        request = new CreateUserRequest();
        request.setFirstName(firstName);
        request.setLastName(lastName);
    }

    @Given("two API user accounts and the first account is logged in")
    public void twoApiUsersFirstLoggedIn() {
        request = new CreateUserRequest();
        createResponse = CucumberHooks.api.createUser(request);
        assertThat(createResponse.getStatusCode()).as("first account creation").isEqualTo(201);

        secondRequest = new CreateUserRequest();
        secondResponse = CucumberHooks.api.createUser(secondRequest);
        assertThat(secondResponse.getStatusCode()).as("second account creation").isEqualTo(201);
        loginCreatedUser();
    }

    @When("the client creates the user account")
    public void clientCreatesUserAccount() {
        createResponse = CucumberHooks.api.createUser(request);
    }

    @Then("user creation status is {int}")
    public void userCreationStatusIs(int expectedStatus) {
        assertThat(createResponse.getStatusCode())
                .as("User creation response status")
                .isEqualTo(expectedStatus);
    }

    @And("the created user response matches the request")
    public void createdUserResponseMatchesRequest() {
        User user = createResponse.getUser();
        assertThat(user).as("Created user response").isNotNull();
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(user.getFirstName()).as("First name").isEqualTo(request.getFirstName());
        softly.assertThat(user.getLastName()).as("Last name").isEqualTo(request.getLastName());
        softly.assertThat(user.getUsername()).as("Username").isEqualTo(request.getUsername());
        softly.assertThat(user.getEmail()).as("Email").isEqualTo(request.getEmail());
        softly.assertThat(user.getBalance()).as("Initial balance").isZero();
        softly.assertAll();
    }

    @When("the client logs in with the created user account")
    public void clientLogsInWithCreatedUserAccount() {
        loginCreatedUser();
    }

    @Then("login response status is {int}")
    public void loginResponseStatusIs(int expectedStatus) {
        assertThat(loginResponse.getStatusCode())
                .as("Login response status")
                .isEqualTo(expectedStatus);
    }

    @And("login response contains the created user details")
    public void loginResponseContainsCreatedUserDetails() {
        User user = loginResponse.getUser();
        assertThat(user).as("Logged-in user").isNotNull();
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(user.getFirstName()).as("First name").isEqualTo(request.getFirstName());
        softly.assertThat(user.getLastName()).as("Last name").isEqualTo(request.getLastName());
        softly.assertThat(user.getEmail()).as("Email").isEqualTo(request.getEmail());
        softly.assertThat(user.getBalance()).as("Account balance").isZero();
        softly.assertThat(user.getPassword()).as("Returned password is hashed")
                .isNotEqualTo(request.getPassword());
        softly.assertAll();
    }

    @And("the user validation response contains the required field errors")
    public void userValidationResponseContainsRequiredFieldErrors() {
        JsonArray errors = createResponse.getErrors();
        assertThat(errors).as("Top-level validation errors").isNotNull().hasSize(1);
        JsonObject error = errors.get(0).getAsJsonObject();
        JsonArray nested = error.getAsJsonArray("nestedErrors");
        assertThat(nested).as("Nested validation errors").isNotNull().hasSize(6);
        List<String> details = nested.asList().stream()
                .map(item -> item.getAsJsonObject().get("param").getAsString()
                        + "|" + item.getAsJsonObject().get("msg").getAsString()
                        + "|" + item.getAsJsonObject().get("location").getAsString())
                .toList();
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(createResponse.getUser()).as("Rejected user response").isNull();
        softly.assertThat(error.get("param").getAsString()).as("Top-level error param").isEqualTo("_error");
        softly.assertThat(error.get("msg").getAsString()).as("Top-level error message")
                .isEqualTo("Invalid value(s)");
        softly.assertThat(details).as("Invalid field details").containsExactlyInAnyOrder(
                "firstName|Invalid value|body",
                "lastName|Invalid value|body",
                "password|Invalid value|body",
                "balance|Invalid value|body",
                "avatar|Invalid value|body",
                "defaultPrivacyLevel|Invalid value|body");
        softly.assertAll();
    }

    @And("the malformed-email validation error is returned")
    public void malformedEmailValidationErrorIsReturned() {
        JsonArray nested = createResponse.getErrors().get(0).getAsJsonObject()
                .getAsJsonArray("nestedErrors");
        assertThat(nested).as("Malformed email validation errors").hasSize(1);
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(nested.get(0).getAsJsonObject().get("param").getAsString())
                .as("Invalid field").isEqualTo("email");
        softly.assertThat(nested.get(0).getAsJsonObject().get("location").getAsString())
                .as("Validation error location").isEqualTo("body");
        softly.assertAll();
    }

    @When("the client updates only the user's email")
    public void clientUpdatesOnlyUsersEmail() {
        UpdateUserRequest update = new UpdateUserRequest();
        update.setId(createResponse.getUser().getId());
        update.setEmail("rejected-update@example.com");
        updateStatus = CucumberHooks.api.updateUser(update);
    }

    @Then("the user update status is {int}")
    public void userUpdateStatusIs(int expectedStatus) {
        assertThat(updateStatus).as("User update response status").isEqualTo(expectedStatus);
    }

    @And("the stored user remains unchanged")
    public void storedUserRemainsUnchanged() {
        loginCreatedUser();
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(loginResponse.getUser().getId()).as("User ID")
                .isEqualTo(createResponse.getUser().getId());
        softly.assertThat(loginResponse.getUser().getEmail()).as("Email")
                .isEqualTo(request.getEmail());
        softly.assertThat(loginResponse.getUser().getFirstName()).as("First name")
                .isEqualTo(request.getFirstName());
        softly.assertAll();
    }

    @When("the client updates the user's balance to {long}")
    public void clientUpdatesUserBalance(long balance) {
        updateStatus = CucumberHooks.api.updateUserBalance(createResponse.getUser().getId(), balance);
    }

    @When("the client updates the user's first name to {string}")
    public void clientUpdatesUserFirstName(String firstName) {
        UpdateUserRequest update = new UpdateUserRequest();
        update.setId(createResponse.getUser().getId());
        update.setFirstName(firstName);
        updateStatus = CucumberHooks.api.updateUser(update);
    }

    @When("the client updates the user's default privacy level to {string}")
    public void clientUpdatesUserDefaultPrivacyLevel(String privacyLevel) {
        UpdateUserRequest update = new UpdateUserRequest();
        update.setId(createResponse.getUser().getId());
        update.setDefaultPrivacyLevel(privacyLevel);
        updateStatus = CucumberHooks.api.updateUser(update);
    }

    @And("a new login returns the updated balance {long}")
    public void newLoginReturnsUpdatedBalance(long balance) {
        loginCreatedUser();
        assertThat(loginResponse.getUser().getBalance())
                .as("Updated balance")
                .isEqualTo(balance);
    }

    @And("a new login returns the updated first name {string}")
    public void newLoginReturnsUpdatedFirstName(String firstName) {
        loginCreatedUser();
        assertThat(loginResponse.getUser().getFirstName())
                .as("Updated first name")
                .isEqualTo(firstName);
    }

    @And("a new login returns the default privacy level {string}")
    public void newLoginReturnsPrivacyLevel(String privacyLevel) {
        loginCreatedUser();
        assertThat(loginResponse.getUser().getDefaultPrivacyLevel())
                .as("Updated default privacy level")
                .isEqualTo(privacyLevel);
    }

    @And("a new login returns the original default privacy level")
    public void newLoginReturnsOriginalPrivacyLevel() {
        loginCreatedUser();
        assertThat(loginResponse.getUser().getDefaultPrivacyLevel())
                .as("Default privacy level after rejected update")
                .isEqualTo(originalPrivacyLevel);
    }

    @When("the first account updates the second account's first name")
    public void firstAccountUpdatesSecondAccountsFirstName() {
        UpdateUserRequest update = new UpdateUserRequest();
        update.setId(secondResponse.getUser().getId());
        update.setFirstName("unauthorized-" + request.getUsername());
        updateStatus = CucumberHooks.api.updateUser(update);
    }

    @And("the second user's stored details remain unchanged")
    public void secondUsersStoredDetailsRemainUnchanged() {
        DualDatabase database = CucumberHooks.api.getDatabase();
        database.assertFieldsInBoth("users", secondResponse.getUser().getId(), Map.of(
                "firstName", secondRequest.getFirstName(),
                "lastName", secondRequest.getLastName(),
                "username", secondRequest.getUsername(),
                "email", secondRequest.getEmail()));
    }

    @And("the created user is stored with the supplied names in both databases")
    public void createdUserStoredWithSuppliedNames() {
        String userId = createResponse.getUser().getId();
        DualDatabase database = CucumberHooks.api.getDatabase();
        database.awaitRowInBoth("users", userId);
        database.assertFieldsInBoth("users", userId, Map.of(
                "firstName", request.getFirstName(),
                "lastName", request.getLastName(),
                "email", request.getEmail()));
    }

    private void loginCreatedUser() {
        loginResponse = CucumberHooks.api.login(request.getUsername(), request.getPassword());
        assertThat(loginResponse.getStatusCode()).as("login status").isEqualTo(200);
        assertThat(loginResponse.getUser()).as("logged-in user").isNotNull();
    }
}
