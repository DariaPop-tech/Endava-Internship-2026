package ui.tests;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import framework.config.ConfigManager;
import framework.data.DataManager;
import ui.base.BaseTest;
import ui.pages.HomePage;
import ui.pages.LoginPage;
import ui.pages.NewTransactionPage;

class LegacyTransactionTest extends BaseTest {
    private static final String TEST_DATA_FILE = "legacy-transactions.csv";
    private static final String RECIPIENT_COLUMN = "recipient";
    private static final String AMOUNT_COLUMN = "amount";
    private static final String NOTE_COLUMN = "note";

    private HomePage homePage;

    @BeforeEach
    void signIn() {
        LoginPage loginPage = new LoginPage();
        loginPage.init(page);
        loginPage.openLoginPage(ConfigManager.get("base.url"));

        homePage = loginPage.login(
                ConfigManager.get("login.username"),
                ConfigManager.get("login.password")
        );
    }

    @Test
    void userCanReturnToTransactionsAfterPayment() {
        Map<String, String> data =
                DataManager.getData("userCanReturnToTransactionsAfterPayment", TEST_DATA_FILE);
        NewTransactionPage transactionPage = homePage.createTransaction(
                data.get(RECIPIENT_COLUMN),
                data.get(AMOUNT_COLUMN),
                data.get(NOTE_COLUMN)
        );

        assertTrue(transactionPage.isReturnToTransactionsVisible(),
                "Return to transactions should be available after payment");
    }

    @Test
    void userRemainsOnTransactionPageAfterPayment() {
        Map<String, String> data =
                DataManager.getData("userRemainsOnTransactionPageAfterPayment", TEST_DATA_FILE);
        NewTransactionPage transactionPage = homePage.createTransaction(
                data.get(RECIPIENT_COLUMN),
                data.get(AMOUNT_COLUMN),
                data.get(NOTE_COLUMN)
        );

        assertTrue(transactionPage.isOnTransactionPage(),
                "The transaction page should remain open after payment");
    }

    @Test
    void userCanStartAnotherTransactionAfterPayment() {
        Map<String, String> data =
                DataManager.getData("userCanStartAnotherTransactionAfterPayment", TEST_DATA_FILE);
        NewTransactionPage transactionPage = homePage.createTransaction(
                data.get(RECIPIENT_COLUMN),
                data.get(AMOUNT_COLUMN),
                data.get(NOTE_COLUMN)
        );

        assertTrue(transactionPage.isCreateAnotherTransactionVisible(),
                "Create another transaction should be available after payment");
    }
}
