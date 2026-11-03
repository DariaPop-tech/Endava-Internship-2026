package ui.tests;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import framework.config.ConfigManager;
import ui.base.BaseTest;
import ui.pages.HomePage;
import ui.pages.LoginPage;

class LoginTest extends BaseTest {

    @Test
    void userCanLoginSuccessfully() {
        LoginPage loginPage = new LoginPage();
        loginPage.init(page);

        loginPage.openLoginPage(ConfigManager.get("base.url"));

        HomePage homePage = loginPage.login(
                ConfigManager.get("login.username"),
                ConfigManager.get("login.password")
        );

        assertTrue( homePage.isHomePageVisible(),
                "Transaction list should be visible after successful login neaparat"
        );

        assertTrue( homePage.isLogoutButtonVisible(),
                "Logout button should be visible after successful login"
        );
    }

    @Test
    void userCannotLoginWithInvalidCredentials() {
        LoginPage loginPage = new LoginPage();
        loginPage.init(page);

        loginPage.openLoginPage(ConfigManager.get("base.url"));
        loginPage.enterUsername("invalid-user");
        loginPage.enterPassword("invalid-password");
        loginPage.clickLogin();

        assertTrue(loginPage.isInvalidCredentialsMessageVisible(),
                "Invalid credentials error should be visible");
        assertTrue(loginPage.isOnLoginPage(),
                "User should remain on the sign-in page after a failed login");
    }
}