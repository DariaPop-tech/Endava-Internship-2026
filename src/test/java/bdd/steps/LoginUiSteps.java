package bdd.steps;

import bdd.hooks.CucumberHooks;
import framework.config.ConfigManager;
import framework.data.DataManager;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import ui.pages.HomePage;
import ui.pages.LoginPage;
import ui.pages.MyAccountPage;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class LoginUiSteps {

    private LoginPage loginPage;
    private HomePage homePage;
    private MyAccountPage myAccountPage;

    @Given("the user opens the login page")
    public void userOpensLoginPage() {
        loginPage = new LoginPage();
        loginPage.init(CucumberHooks.ui.currentPage());
        loginPage.openLoginPage(ConfigManager.get("base.url"));
    }

    @When("the user logs in with configured credentials")
    public void userLogsInWithConfiguredCredentials() {
        homePage = loginPage.login(
                ConfigManager.get("login.username"),
                ConfigManager.get("login.password")
        );
    }

    @When("the user logs in with invalid credentials")
    public void userLogsInWithInvalidCredentials() {
        Map<String, String> testData = DataManager.getData(
                "userCannotLoginWithInvalidCredentials",
                "login.csv");
        loginPage.enterUsername(testData.get("username"));
        loginPage.enterPassword(testData.get("password"));
        loginPage.clickLogin();
    }

    @Then("the home page is displayed")
    public void homePageDisplayed() {
        assertTrue(homePage.isHomePageVisible(),
                "Transaction list should be visible after successful login");
    }

    @Then("the logout button is displayed")
    public void logoutButtonDisplayed() {
        assertTrue(homePage.isLogoutButtonVisible(),
                "Logout button should be visible after successful login");
    }

    @Then("the invalid credentials message is displayed")
    public void invalidCredentialsMessageDisplayed() {
        assertTrue(loginPage.isInvalidCredentialsMessageVisible(),
                "Invalid credentials error should be visible");
    }

    @Then("the user remains on the login page")
    public void userRemainsOnLoginPage() {
        assertTrue(loginPage.isOnLoginPage(),
                "User should remain on the sign-in page after a failed login");
    }

    @When("the user navigates to My Account")
    public void userNavigatesToMyAccount() {
        myAccountPage = homePage.navigateToMyAccount();
    }

    @Then("the My Account page is displayed")
    public void myAccountPageDisplayed() {
        assertTrue(myAccountPage.isMyAccountPageVisible(),
                "My Account page should be visible after navigation");
    }
}