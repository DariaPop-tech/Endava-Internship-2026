package api.tests;

import api.base.BaseApiTest;
import api.model.request.CreateUserRequest;
import api.model.request.UpdateUserRequest;
import api.model.response.CreateUserResponse;
import api.model.response.LoginResponse;
import api.model.response.User;
import framework.apiConfigs.HttpStatus;
import framework.databaseUtils.model.UserRow;
import framework.databaseUtils.tables.UsersTable;
import api.validations.database.UserTableValidations;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
public class UserApiTests extends BaseApiTest {

    @Tag("API-Tests")
    @Test
    void createUserAndLoginReturnsCreatedUserDetails() {

        CreateUserRequest createUserRequest = new CreateUserRequest();
        CreateUserResponse createUserResponse = userApi.createUser(createUserRequest);

        assertEquals(HttpStatus.CREATED.getCode(), createUserResponse.getStatusCode(), "Incorrect account creation status code");
        assertNotNull(createUserResponse.getUser(), "Created account was not returned");

        //Login response details correlation to simulate a "GET created account details"
        LoginResponse loginResponse = loginApi.login(createUserRequest.getUsername(), createUserRequest.getPassword());

        assertEquals(HttpStatus.OK.getCode(), loginResponse.getStatusCode(), "Incorrect login status code");
        User user = loginResponse.getUser();
        assertNotNull(user, "Login response did not contain a user");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(user.getFirstName()).as("First name returned by login").isEqualTo(createUserRequest.getFirstName());
        softly.assertThat(user.getLastName()).as("Last name returned by login").isEqualTo(createUserRequest.getLastName());
        softly.assertThat(user.getEmail()).as("Email returned by login").isEqualTo(createUserRequest.getEmail());
        softly.assertThat(user.getBalance()).as("New user's balance").isZero();
        softly.assertThat(user.getPassword()).as("Password returned by login").isNotEqualTo(createUserRequest.getPassword());
        softly.assertAll();

    }

    @Tag("API-Tests")
    @Test
    void rejectsCreateUserWhenNoRequiredUserFieldsProvided() {
        CreateUserRequest createUserRequest = new CreateUserRequest();
        createUserRequest.setFirstName(null);
        createUserRequest.setLastName(null);
        createUserRequest.setPassword(null);
        createUserRequest.setBalance(null);

        CreateUserResponse createUserResponse = userApi.createUser(createUserRequest);

        assertEquals(422, createUserResponse.getStatusCode(), "Expected validation failure for an incomplete user payload");

        assertThat(createUserResponse.getErrors())
                .as("Top-level validation errors")
                .isNotNull()
                .hasSize(1);

        var validationError = createUserResponse.getErrors().get(0).getAsJsonObject();
        assertThat(validationError.getAsJsonArray("nestedErrors"))
                .as("Nested validation errors for the invalid user fields")
                .isNotNull()
                .hasSize(6);

        List<String> nestedErrorDetails = StreamSupport
                .stream(validationError.getAsJsonArray("nestedErrors").spliterator(), false)
                .map(error -> error.getAsJsonObject())
                .map(error -> error.get("param").getAsString()
                        + "|" + error.get("msg").getAsString()
                        + "|" + error.get("location").getAsString())
                .toList();

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(createUserResponse.getUser())
                .as("User response for a rejected signup")
                .isNull();
        softly.assertThat(validationError.get("param").getAsString())
                .as("Top-level validation error param")
                .isEqualTo("_error");
        softly.assertThat(validationError.get("msg").getAsString())
                .as("Top-level validation error message")
                .isEqualTo("Invalid value(s)");
        softly.assertThat(nestedErrorDetails)
                .as("Invalid user field params, messages, and locations")
                .containsExactlyInAnyOrder(
                        "firstName|Invalid value|body",
                        "lastName|Invalid value|body",
                        "password|Invalid value|body",
                        "balance|Invalid value|body",
                        "avatar|Invalid value|body",
                        "defaultPrivacyLevel|Invalid value|body"
                );
        softly.assertAll();
    }

    @Tag("API-Tests")
    @Tag("known-issue")
    @Test
    void rejectsCreateUserWithMalformedEmail() {
        CreateUserRequest createUserRequest = new CreateUserRequest();
        createUserRequest.setEmail("invalid-email");

        CreateUserResponse createUserResponse = userApi.createUser(createUserRequest);

        assertEquals(422, createUserResponse.getStatusCode(),
                "Expected validation failure for a malformed email");
        assertNull(createUserResponse.getUser(),
                "A user should not be created when the email is malformed");
        assertThat(createUserResponse.getErrors())
                .as("Top-level validation errors")
                .isNotNull()
                .hasSize(1);

        var nestedErrors = createUserResponse.getErrors().get(0).getAsJsonObject()
                .getAsJsonArray("nestedErrors");
        assertThat(nestedErrors)
                .as("Nested validation errors for malformed email")
                .isNotNull()
                .hasSize(1);

        var emailError = nestedErrors.get(0).getAsJsonObject();
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(emailError.get("param").getAsString())
                .as("Invalid field")
                .isEqualTo("email");
        softly.assertThat(emailError.get("location").getAsString())
                .as("Validation error location")
                .isEqualTo("body");
        softly.assertAll();
    }

    @Tag("API-Tests")
    @Test
    void rejectsUserUpdateWhenNoUpdatableFieldIsProvided() {
        CreateUserRequest createUserRequest = new CreateUserRequest();
        CreateUserResponse createUserResponse = userApi.createUser(createUserRequest);

        assertEquals(HttpStatus.CREATED.getCode(), createUserResponse.getStatusCode(),
                "Incorrect account creation status code");
        assertNotNull(createUserResponse.getUser(), "Created account was not returned");

        LoginResponse loginResponse = loginApi.login(
                createUserRequest.getUsername(), createUserRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), loginResponse.getStatusCode(),
                "Incorrect login status code");
        assertNotNull(loginResponse.getUser(), "Login response did not contain a user");
        assertEquals(createUserResponse.getUser().getId(), loginResponse.getUser().getId(),
                "Logged-in user did not match the newly created account");

        UpdateUserRequest updateUserRequest = new UpdateUserRequest();
        updateUserRequest.setId(createUserResponse.getUser().getId());
        updateUserRequest.setEmail("rejected-update@example.com");

        int updateStatus = userApi.updateUserWithStatus(updateUserRequest);
        assertEquals(422, updateStatus,
                "Expected validation failure when an update contains only an email");

        UsersTable usersTable = new UsersTable();
        List<UserRow> userRows = usersTable.getRowsForId(createUserRequest.getUsername());
        assertEquals(1, userRows.size(),
                "Expected exactly one database row for the newly created user");
        UserTableValidations.validateTableRows(
                userRows.get(0), createUserRequest, createUserRequest.getBalance());
    }

    @Tag("API-Tests")
    @Test
    void updatesOwnAccountBalanceAndPersistsIt() {
        CreateUserRequest createUserRequest = new CreateUserRequest();
        CreateUserResponse createUserResponse = userApi.createUser(createUserRequest);

        assertEquals(HttpStatus.CREATED.getCode(), createUserResponse.getStatusCode(),
                "Incorrect account creation status code");
        assertNotNull(createUserResponse.getUser(), "Created account was not returned");

        LoginResponse loginResponse = loginApi.login(
                createUserRequest.getUsername(), createUserRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), loginResponse.getStatusCode(),
                "Incorrect login status code");
        assertNotNull(loginResponse.getUser(), "Login response did not contain a user");
        assertEquals(createUserResponse.getUser().getId(), loginResponse.getUser().getId(),
                "Logged-in user did not match the newly created account");

        long updatedBalance = 2500L;
        int updateStatus = userApi.updateUserBalance(
                createUserResponse.getUser().getId(), updatedBalance);
        assertEquals(HttpStatus.NO_CONTENT.getCode(), updateStatus,
                "Incorrect balance update status code");

        LoginResponse updatedLoginResponse = loginApi.login(
                createUserRequest.getUsername(), createUserRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), updatedLoginResponse.getStatusCode(),
                "Incorrect status code when reloading the updated account");
        assertNotNull(updatedLoginResponse.getUser(),
                "Updated account was not returned after logging in again");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(updatedLoginResponse.getUser().getId())
                .as("User ID after reloading the account")
                .isEqualTo(createUserResponse.getUser().getId());
        softly.assertThat(updatedLoginResponse.getUser().getBalance())
                .as("Persisted balance after reloading the account")
                .isEqualTo(updatedBalance);
        softly.assertAll();
    }

    static Stream<Arguments> updatedFirstNames() {
        return Stream.of(
                Arguments.of("UpdatedAda"),
                Arguments.of("UpdatedGrace")
        );
    }

    static Stream<Arguments> privacyLevels() {
        return Stream.of(
                Arguments.of("public"),
                Arguments.of("private"),
                Arguments.of("contacts")
        );
    }

    static Stream<Arguments> invalidPrivacyLevels() {
        return Stream.of(
                Arguments.of("friends"),
                Arguments.of("unlisted")
        );
    }

    @Tag("API-Tests")
    @ParameterizedTest(name = "persists updated first name {0}")
    @MethodSource("updatedFirstNames")
    void updatesOwnFirstNameAndPersistsIt(String updatedFirstName) {
        CreateUserRequest createUserRequest = new CreateUserRequest();
        CreateUserResponse createUserResponse = userApi.createUser(createUserRequest);

        assertEquals(HttpStatus.CREATED.getCode(), createUserResponse.getStatusCode(),
                "Incorrect account creation status code");
        assertNotNull(createUserResponse.getUser(), "Created account was not returned");

        LoginResponse loginResponse = loginApi.login(
                createUserRequest.getUsername(), createUserRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), loginResponse.getStatusCode(),
                "Incorrect login status code");
        assertNotNull(loginResponse.getUser(), "Login response did not contain a user");
        assertEquals(createUserResponse.getUser().getId(), loginResponse.getUser().getId(),
                "Logged-in user did not match the newly created account");

        UpdateUserRequest updateUserRequest = new UpdateUserRequest();
        updateUserRequest.setId(createUserResponse.getUser().getId());
        updateUserRequest.setFirstName(updatedFirstName);

        int updateStatus = userApi.updateUserWithStatus(updateUserRequest);
        assertEquals(HttpStatus.NO_CONTENT.getCode(), updateStatus,
                "Incorrect first-name update status code");

        LoginResponse updatedLoginResponse = loginApi.login(
                createUserRequest.getUsername(), createUserRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), updatedLoginResponse.getStatusCode(),
                "Incorrect status code when reloading the updated account");
        assertNotNull(updatedLoginResponse.getUser(),
                "Updated account was not returned after logging in again");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(updatedLoginResponse.getUser().getId())
                .as("User ID after reloading the account")
                .isEqualTo(createUserResponse.getUser().getId());
        softly.assertThat(updatedLoginResponse.getUser().getFirstName())
                .as("Persisted first name after reloading the account")
                .isEqualTo(updatedFirstName);
        softly.assertAll();
    }

    @Tag("API-Tests")
    @ParameterizedTest(name = "persists privacy level {0}")
    @MethodSource("privacyLevels")
    void updatesOwnDefaultPrivacyLevelAndPersistsIt(String privacyLevel) {
        CreateUserRequest createUserRequest = new CreateUserRequest();
        CreateUserResponse createUserResponse = userApi.createUser(createUserRequest);

        assertEquals(HttpStatus.CREATED.getCode(), createUserResponse.getStatusCode(),
                "Incorrect account creation status code");
        assertNotNull(createUserResponse.getUser(), "Created account was not returned");

        LoginResponse loginResponse = loginApi.login(
                createUserRequest.getUsername(), createUserRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), loginResponse.getStatusCode(),
                "Incorrect login status code");
        assertNotNull(loginResponse.getUser(), "Login response did not contain a user");
        assertEquals(createUserResponse.getUser().getId(), loginResponse.getUser().getId(),
                "Logged-in user did not match the newly created account");

        UpdateUserRequest updateUserRequest = new UpdateUserRequest();
        updateUserRequest.setId(createUserResponse.getUser().getId());
        updateUserRequest.setDefaultPrivacyLevel(privacyLevel);

        int updateStatus = userApi.updateUserWithStatus(updateUserRequest);
        assertEquals(HttpStatus.NO_CONTENT.getCode(), updateStatus,
                "Incorrect default-privacy-level update status code");

        LoginResponse updatedLoginResponse = loginApi.login(
                createUserRequest.getUsername(), createUserRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), updatedLoginResponse.getStatusCode(),
                "Incorrect status code when reloading the updated account");
        assertNotNull(updatedLoginResponse.getUser(),
                "Updated account was not returned after logging in again");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(updatedLoginResponse.getUser().getId())
                .as("User ID after reloading the account")
                .isEqualTo(createUserResponse.getUser().getId());
        softly.assertThat(updatedLoginResponse.getUser().getDefaultPrivacyLevel())
                .as("Persisted default privacy level after reloading the account")
                .isEqualTo(privacyLevel);
        softly.assertAll();
    }

    @Tag("API-Tests")
    @ParameterizedTest(name = "rejects invalid privacy level {0}")
    @MethodSource("invalidPrivacyLevels")
    void rejectsInvalidDefaultPrivacyLevelAndPreservesExistingValue(String privacyLevel) {
        CreateUserRequest createUserRequest = new CreateUserRequest();
        CreateUserResponse createUserResponse = userApi.createUser(createUserRequest);

        assertEquals(HttpStatus.CREATED.getCode(), createUserResponse.getStatusCode(),
                "Incorrect account creation status code");
        assertNotNull(createUserResponse.getUser(), "Created account was not returned");

        LoginResponse loginResponse = loginApi.login(
                createUserRequest.getUsername(), createUserRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), loginResponse.getStatusCode(),
                "Incorrect login status code");
        assertNotNull(loginResponse.getUser(), "Login response did not contain a user");
        assertEquals(createUserResponse.getUser().getId(), loginResponse.getUser().getId(),
                "Logged-in user did not match the newly created account");
        String originalPrivacyLevel = loginResponse.getUser().getDefaultPrivacyLevel();

        UpdateUserRequest updateUserRequest = new UpdateUserRequest();
        updateUserRequest.setId(createUserResponse.getUser().getId());
        updateUserRequest.setDefaultPrivacyLevel(privacyLevel);

        int updateStatus = userApi.updateUserWithStatus(updateUserRequest);
        assertEquals(422, updateStatus,
                "An unsupported default privacy level should be rejected");

        LoginResponse reloadedLoginResponse = loginApi.login(
                createUserRequest.getUsername(), createUserRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), reloadedLoginResponse.getStatusCode(),
                "Incorrect status code when reloading the account");
        assertNotNull(reloadedLoginResponse.getUser(),
                "Account was not returned after the rejected update");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(reloadedLoginResponse.getUser().getId())
                .as("User ID after rejected update")
                .isEqualTo(createUserResponse.getUser().getId());
        softly.assertThat(reloadedLoginResponse.getUser().getDefaultPrivacyLevel())
                .as("Default privacy level after rejected update")
                .isEqualTo(originalPrivacyLevel);
        softly.assertAll();
    }

    @Test
    @Tag("known-issue")
    void rejectsUpdatingAnotherUsersAccount() {
        CreateUserRequest attackerRequest = new CreateUserRequest();
        CreateUserResponse attackerCreation = userApi.createUser(attackerRequest);
        assertEquals(HttpStatus.CREATED.getCode(), attackerCreation.getStatusCode(),
                "Incorrect attacker account creation status code");
        assertNotNull(attackerCreation.getUser(), "Attacker account was not returned");

        CreateUserRequest victimRequest = new CreateUserRequest();
        CreateUserResponse victimCreation = userApi.createUser(victimRequest);
        assertEquals(HttpStatus.CREATED.getCode(), victimCreation.getStatusCode(),
                "Incorrect victim account creation status code");
        assertNotNull(victimCreation.getUser(), "Victim account was not returned");

        LoginResponse loginResponse = loginApi.login(
                attackerRequest.getUsername(), attackerRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), loginResponse.getStatusCode(),
                "Incorrect login status code");
        assertNotNull(loginResponse.getUser(), "Login response did not contain a user");
        assertEquals(attackerCreation.getUser().getId(), loginResponse.getUser().getId(),
                "Logged-in user did not match the attacker account");

        UpdateUserRequest updateRequest = new UpdateUserRequest();
        updateRequest.setId(victimCreation.getUser().getId());
        updateRequest.setFirstName("unauthorized-" + attackerRequest.getUsername());

        int updateStatus = userApi.updateUserWithStatus(updateRequest);
        assertEquals(HttpStatus.UNAUTHORIZED.getCode(), updateStatus,
                "A logged-in user must not update another user's account (KI-04)");

        UsersTable usersTable = new UsersTable();
        List<UserRow> victimRows = usersTable.getRowsForId(victimRequest.getUsername());
        assertEquals(1, victimRows.size(), "Expected exactly one database row for the victim account");
        UserTableValidations.validateTableRows(
                victimRows.get(0), victimRequest, victimRequest.getBalance());
    }

    static Stream<Arguments> userData() {
        return Stream.of(
                Arguments.of("Ada", "Lovelace"),
                Arguments.of("Grace", "Hopper")
        );
    }

    @Tag("API-Tests")
    @ParameterizedTest(name = "persisted user data for {0} {1}")
    @MethodSource("userData")
    void createUserAndValidateStoredData(String firstName, String lastName) {
        CreateUserRequest createUserRequest = new CreateUserRequest();
        createUserRequest.setFirstName(firstName);
        createUserRequest.setLastName(lastName);

        CreateUserResponse createUserResponse = userApi.createUser(createUserRequest);

        assertEquals(HttpStatus.CREATED.getCode(), createUserResponse.getStatusCode(), "Incorrect account creation status code");
        assertNotNull(createUserResponse.getUser(), "Created account was not returned");

        // Database validations
        UsersTable usersTable = new UsersTable();
        List<UserRow> userRowList = usersTable.getRowsForId(createUserRequest.getUsername());
        assertEquals(1, userRowList.size(), "Expected 1 row for username " + createUserRequest.getUsername());

        UserRow userRow = userRowList.get(0);
        SoftAssertions softlyAssertDatabaseDetails = new SoftAssertions();
        softlyAssertDatabaseDetails.assertThat(userRow.getFirstName()).as("First name extracted from database").isEqualTo(createUserRequest.getFirstName());
        softlyAssertDatabaseDetails.assertThat(userRow.getLastName()).as("Last name extracted from database").isEqualTo(createUserRequest.getLastName());
        softlyAssertDatabaseDetails.assertThat(userRow.getEmail()).as("Email extracted from database").isEqualTo(createUserRequest.getEmail());
        softlyAssertDatabaseDetails.assertAll();
    }


}
