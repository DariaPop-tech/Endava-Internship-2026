package ui.tests;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import framework.data.DataManager;
import ui.base.BaseTest;
import ui.pages.HomePage;
import ui.pages.NewTransactionPage;
import ui.pages.TransactionDetailPage;

class TransactionTest extends BaseTest {
    private static final String TRANSACTION_TEST_DATA_FILE = "transactions.csv";
    private static final String AMOUNT_COLUMN = "amount";
    private static final String EXPECTED_AMOUNT_COLUMN = "expectedAmount";

    @Test
    void userCanFindCreatedTransactionInMine() {
        HomePage homePage = loginWithConfiguredUser();
        Map<String, String> testData = DataManager.getData(
                "userCanFindCreatedTransactionInMine",
                TRANSACTION_TEST_DATA_FILE
        );
        String note = "UI test transaction " + UUID.randomUUID();

        NewTransactionPage newTransactionPage = homePage.navigateToNewTransaction();
        newTransactionPage.selectFirstUser();
        newTransactionPage.pay(testData.get(AMOUNT_COLUMN), note);

        homePage.navigateHome();
        homePage.selectMineTab();

        TransactionDetailPage transactionDetailPage = homePage.openTransaction(note);

        assertTrue(transactionDetailPage.isTransactionVisible(),
                "Transaction detail should be visible");
        assertTrue(transactionDetailPage.hasNote(note),
                "Transaction note should match the created transaction");
        assertTrue(transactionDetailPage.hasAmount(testData.get(EXPECTED_AMOUNT_COLUMN)),
                "Transaction amount should match the created transaction");
    }

    @Test
    void userCanCommentOnTransaction() {
        HomePage homePage = loginWithConfiguredUser();
        TransactionDetailPage transactionDetailPage = homePage.openFirstTransaction();
        String comment = "UI test comment " + UUID.randomUUID();

        transactionDetailPage.addComment(comment);

        assertTrue(transactionDetailPage.hasComment(comment),
                "The submitted comment should appear in the transaction comments");
    }
}
