package ui.tests;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import framework.config.ConfigManager;
import ui.base.BaseTest;
import ui.pages.HomePage;
import ui.pages.LoginPage;
import ui.pages.NewTransactionPage;

class LegacyTransactionTest extends BaseTest {
    private static final String RECIPIENT_NAME = "Darrel";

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
        TransactionData data = transactionData("userCanReturnToTransactionsAfterPayment");
        NewTransactionPage transactionPage = createTransaction(data.amount(), data.note());

        assertTrue(transactionPage.isReturnToTransactionsVisible(),
                "Return to transactions should be available after payment");
    }

    @Test
    void userRemainsOnTransactionPageAfterPayment() {
        TransactionData data = transactionData("userRemainsOnTransactionPageAfterPayment");
        NewTransactionPage transactionPage = createTransaction(data.amount(), data.note());

        assertTrue(transactionPage.isOnTransactionPage(),
                "The transaction page should remain open after payment");
    }

    @Test
    void userCanStartAnotherTransactionAfterPayment() {
        TransactionData data = transactionData("userCanStartAnotherTransactionAfterPayment");
        NewTransactionPage transactionPage = createTransaction(data.amount(), data.note());

        assertTrue(transactionPage.isCreateAnotherTransactionVisible(),
                "Create another transaction should be available after payment");
    }

    private TransactionData transactionData(String testName) {
        var resource = LegacyTransactionTest.class.getResourceAsStream(
                "/testdata/legacy-transactions.csv"
        );
        if (resource == null) {
            throw new IllegalStateException("Could not find legacy-transactions.csv");
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource, StandardCharsets.UTF_8))) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] values = line.split(",", 3);
                if (values.length == 3 && values[0].equals(testName)) {
                    return new TransactionData(values[1], values[2]);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read legacy-transactions.csv", e);
        }

        throw new IllegalStateException("No transaction data found for " + testName);
    }

    private NewTransactionPage createTransaction(String amount, String note) {
        NewTransactionPage transactionPage = homePage.navigateToNewTransaction();
        transactionPage.selectUser(RECIPIENT_NAME);
        transactionPage.pay(amount, note);
        return transactionPage;
    }

    private record TransactionData(String amount, String note) {
    }
}
