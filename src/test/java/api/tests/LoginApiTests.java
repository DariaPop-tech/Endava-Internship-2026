package api.tests;

import api.base.BaseApiTest;
import api.model.response.LoginResponse;
import framework.config.ConfigManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("integration")
public class LoginApiTests extends BaseApiTest {

    @Test
    void loginWithConfiguredCredentials() {
        String username = ConfigManager.get("login.username");
        String password = ConfigManager.get("login.password");

        LoginResponse loginResponse = loginApi.login(username, password);

        assertEquals(200, loginResponse.getStatusCode(), "Incorrect status code returned");
        assertEquals(username, loginResponse.getUser().getUsername(), "Incorrect username returned");
    }
}
