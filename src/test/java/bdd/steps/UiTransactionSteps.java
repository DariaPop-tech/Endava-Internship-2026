package bdd.steps;

import bdd.hooks.CucumberHooks;
import framework.config.ConfigManager;
import framework.data.DataManager;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import ui.pages.HomePage;
import ui.pages.LoginPage;
import ui.pages.NewTransactionPage;
import ui.pages.TransactionDetailPage;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class UiTransactionSteps {

    private HomePage homePage;
    private TransactionDetailPage detailPage;
    private NewTransactionPage newTransactionPage;
    private String transactionNote;
    private String expectedAmount;
    private String comment;

    @Given("the configured user is logged in")
    public void configuredUserIsLoggedIn() {
        LoginPage loginPage = new LoginPage();
        loginPage.init(CucumberHooks.ui.currentPage());
        loginPage.openLoginPage(ConfigManager.get("base.url"));
        homePage = loginPage.login(
                ConfigManager.get("login.username"),
                ConfigManager.get("login.password"));
    }

    @When("the user creates a transaction using the {string} test data")
    public void userCreatesTransactionUsingTestData(String testName) {
        Map<String, String> data = DataManager.getData(testName, "transactions.csv");
        transactionNote = "UI test transaction " + UUID.randomUUID();
        expectedAmount = data.get("expectedAmount");

        newTransactionPage = homePage.navigateToNewTransaction();
        newTransactionPage.selectFirstUser();
        newTransactionPage.pay(data.get("amount"), transactionNote);
        homePage.navigateHome();
        homePage.selectMineTab();
        detailPage = homePage.openTransaction(transactionNote);
    }

    @Then("the transaction is visible in Mine with its note and amount")
    public void transactionVisibleInMineWithNoteAndAmount() {
        assertThat(detailPage.isTransactionVisible())
                .as("Transaction detail should be visible")
                .isTrue();
        assertThat(detailPage.hasNote(transactionNote))
                .as("Transaction note")
                .isTrue();
        assertThat(detailPage.hasAmount(expectedAmount))
                .as("Transaction amount")
                .isTrue();
    }

    @When("the user adds a comment to the first transaction")
    public void userAddsCommentToFirstTransaction() {
        detailPage = homePage.openFirstTransaction();
        comment = "UI test comment " + UUID.randomUUID();
        detailPage.addComment(comment);
    }

    @Then("the comment is visible on the transaction")
    public void commentVisibleOnTransaction() {
        assertThat(detailPage.hasComment(comment))
                .as("Submitted comment")
                .isTrue();
    }

    @When("the user makes a legacy payment using {string}")
    public void userMakesLegacyPayment(String testName) {
        Map<String, String> data = DataManager.getData(testName, "legacy-transactions.csv");
        newTransactionPage = homePage.createTransaction(
                data.get("recipient"),
                data.get("amount"),
                data.get("note"));
    }

    @Then("the return-to-transactions control is visible")
    public void returnToTransactionsControlVisible() {
        assertThat(newTransactionPage.isReturnToTransactionsVisible())
                .as("Return-to-transactions control")
                .isTrue();
    }

    @Then("the transaction page remains open")
    public void transactionPageRemainsOpen() {
        assertThat(newTransactionPage.isOnTransactionPage())
                .as("Current page is the transaction page")
                .isTrue();
    }

    @Then("the create-another-transaction control is visible")
    public void createAnotherTransactionControlVisible() {
        assertThat(newTransactionPage.isCreateAnotherTransactionVisible())
                .as("Create-another-transaction control")
                .isTrue();
    }
}
