package hybrid.utils;

import api.clients.LoginApiClient;
import api.clients.UserApiClient;
import api.model.request.CreateUserRequest;
import api.model.response.CreateUserResponse;
import api.model.response.LoginResponse;
import framework.apiConfigs.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class ApiUtils {

    private UserApiClient userApi;
    private LoginApiClient loginApi;

    public ApiUtils(UserApiClient userApi, LoginApiClient loginApi) {

        this.userApi = userApi;
        this.loginApi = loginApi;
    }

    public LoginResponse login() {
        return login(null, null);
    }

    public LoginResponse login(String username, String password) {
        CreateUserRequest createUserRequest = new CreateUserRequest();
        if (username != null && password != null) {
            createUserRequest.setUsername(username);
            createUserRequest.setPassword(password);
        }
        CreateUserResponse createUserResponse = userApi.createUser(createUserRequest);

        assertEquals(HttpStatus.CREATED.getCode(), createUserResponse.getStatusCode(),
                "Incorrect account creation status code");
        assertNotNull(createUserResponse.getUser(), "Created account was not returned");

        LoginResponse loginResponse = loginApi.login(
                createUserRequest.getUsername(), createUserRequest.getPassword());

        assertEquals(HttpStatus.OK.getCode(), loginResponse.getStatusCode(),
                "Incorrect login status code");
        assertNotNull(loginResponse.getConnectSidCookie(),
                "Login response did not contain a session cookie");
        assertNotNull(loginResponse.getUser(), "Login response did not contain a user");
        return loginResponse;
    }
}
