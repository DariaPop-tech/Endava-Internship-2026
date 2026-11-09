package api.tests;

import api.base.BaseApiTest;
import api.model.request.CreateUserRequest;
import api.model.response.CreateUserResponse;
import api.model.response.LoginResponse;
import api.model.response.User;
import framework.apiConfigs.HttpStatus;
import framework.databaseUtils.model.database.DatabaseUser;
import framework.databaseUtils.tables.UsersTable;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("integration")
public class UserApiTests extends BaseApiTest {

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

    @Test
    public void createUserAndValidateStoredData() {
        CreateUserRequest createUserRequest = new CreateUserRequest();
        CreateUserResponse createUserResponse = userApi.createUser(createUserRequest);

        assertEquals(HttpStatus.CREATED.getCode(), createUserResponse.getStatusCode(), "Incorrect account creation status code");
        assertNotNull(createUserResponse.getUser(), "Created account was not returned");

        // Database validations
        UsersTable usersTable = new UsersTable();
        List<DatabaseUser> databaseUserList = usersTable.getRowsForId(createUserRequest.getUsername());
        assertEquals(1, databaseUserList.size(), "Expected 1 row for username " + createUserRequest.getUsername());

        DatabaseUser databaseUser = databaseUserList.get(0);
        SoftAssertions softlyAssertDatabaseDetails = new SoftAssertions();
        softlyAssertDatabaseDetails.assertThat(databaseUser.getFirstName()).as("First name extracted from database").isEqualTo(createUserRequest.getFirstName());
        softlyAssertDatabaseDetails.assertThat(databaseUser.getLastName()).as("Last name extracted from database").isEqualTo(createUserRequest.getLastName());
        softlyAssertDatabaseDetails.assertThat(databaseUser.getEmail()).as("Email extracted from database").isEqualTo(createUserRequest.getEmail());
        softlyAssertDatabaseDetails.assertAll();
    }

    static Stream<Arguments> userData() {
        return Stream.of(
                Arguments.of("Ada", "Lovelace"),
                Arguments.of("Grace", "Hopper")
        );
    }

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
        List<DatabaseUser> databaseUserList = usersTable.getRowsForId(createUserRequest.getUsername());
        assertEquals(1, databaseUserList.size(), "Expected 1 row for username " + createUserRequest.getUsername());

        DatabaseUser databaseUser = databaseUserList.get(0);
        SoftAssertions softlyAssertDatabaseDetails = new SoftAssertions();
        softlyAssertDatabaseDetails.assertThat(databaseUser.getFirstName()).as("First name extracted from database").isEqualTo(createUserRequest.getFirstName());
        softlyAssertDatabaseDetails.assertThat(databaseUser.getLastName()).as("Last name extracted from database").isEqualTo(createUserRequest.getLastName());
        softlyAssertDatabaseDetails.assertThat(databaseUser.getEmail()).as("Email extracted from database").isEqualTo(createUserRequest.getEmail());
        softlyAssertDatabaseDetails.assertAll();
    }


}
