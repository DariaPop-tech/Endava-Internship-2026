package bdd.steps;

import bdd.hooks.CucumberHooks;
import framework.config.ConfigManager;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import ui.pages.HomePage;
import ui.pages.LoginPage;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class LoginUiSteps {

    private LoginPage loginPage;
    private HomePage homePage;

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
}