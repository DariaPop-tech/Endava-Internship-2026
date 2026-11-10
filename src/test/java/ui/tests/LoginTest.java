package ui.tests;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ui.base.BaseTest;
import ui.pages.HomePage;
import ui.pages.LoginPage;

class LoginTest extends BaseTest {
    private static final String INVALID_USERNAME = "invalid-user";
    private static final String INVALID_PASSWORD = "invalid-password";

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
        LoginPage loginPage = openLoginPage();
        loginPage.enterUsername(INVALID_USERNAME);
        loginPage.enterPassword(INVALID_PASSWORD);
        loginPage.clickLogin();

        assertTrue(loginPage.isInvalidCredentialsMessageVisible(),
                "Invalid credentials error should be visible");
        assertTrue(loginPage.isOnLoginPage(),
                "User should remain on the sign-in page after a failed login");
    }
}