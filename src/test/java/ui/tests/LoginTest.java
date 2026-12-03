package ui.tests;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import framework.data.DataManager;
import ui.base.BaseTest;
import ui.pages.HomePage;
import ui.pages.LoginPage;

class LoginTest extends BaseTest {
    private static final String LOGIN_TEST_DATA_FILE = "login.csv";
    private static final String USERNAME_COLUMN = "username";
    private static final String PASSWORD_COLUMN = "password";

    @Test
    void userCanLoginSuccessfully() {
        HomePage homePage = loginWithConfiguredUser();

        assertTrue(homePage.isHomePageVisible(),
                "Transaction list should be visible after successful login");

        assertTrue(homePage.isLogoutButtonVisible(),
                "Logout button should be visible after successful login");
    }

    @Test
    void userCannotLoginWithInvalidCredentials() {
        Map<String, String> testData = DataManager.getData(
                "userCannotLoginWithInvalidCredentials",
                LOGIN_TEST_DATA_FILE
        );
        LoginPage loginPage = openLoginPage();
        loginPage.enterUsername(testData.get(USERNAME_COLUMN));
        loginPage.enterPassword(testData.get(PASSWORD_COLUMN));
        loginPage.clickLogin();

        assertTrue(loginPage.isInvalidCredentialsMessageVisible(),
                "Invalid credentials error should be visible");
        assertTrue(loginPage.isOnLoginPage(),
                "User should remain on the sign-in page after a failed login");
    }
}