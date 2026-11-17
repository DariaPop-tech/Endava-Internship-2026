package api.tests;

import api.base.BaseApiTest;
import api.model.response.ListBankAccountResponse;
import api.model.response.LoginResponse;
import framework.config.ConfigManager;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("integration")
public class LoginApiTests extends BaseApiTest {

    @Tag("API-Tests")
    @Test
    void loginWithConfiguredCredentials() {
        String username = ConfigManager.get("login.username");
        String password = ConfigManager.get("login.password");

        LoginResponse loginResponse = loginApi.login(username, password);

        assertEquals(200, loginResponse.getStatusCode(), "Incorrect status code returned");
        assertEquals(username, loginResponse.getUser().getUsername(), "Incorrect username returned");
    }

    @Tag("API-Tests")
    @Test
    void loginAndListBankAccounts() {

        String username = ConfigManager.get("login.username");
        String password = ConfigManager.get("login.password");

        LoginResponse loginResponse = loginApi.login(username, password);

        assertEquals(200, loginResponse.getStatusCode(), "Incorrect status code returned");
        SoftAssertions softAssertions = new SoftAssertions();
        softAssertions.assertThat(loginResponse.getUser().getUsername())
                .as("Username")
                .isEqualTo(username);
        softAssertions.assertThat(loginResponse.getUser().getPassword())
                .as("Password").isNotNull();
        softAssertions.assertThat(loginResponse.getUser().getBalance()).as("Balance").isEqualTo(150953);
        softAssertions.assertAll();

        ListBankAccountResponse bankAccountResponse = bankAccountApi.listBankAccounts();

        assertNotNull(bankAccountResponse.getData());
        assertNotNull(bankAccountResponse.getData().getListBankAccount());
    }
}
