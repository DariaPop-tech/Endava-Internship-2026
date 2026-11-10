package ui.tests;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ui.base.BaseTest;
import ui.pages.HomePage;
import ui.pages.NewTransactionPage;
import ui.pages.TransactionDetailPage;

class TransactionTest extends BaseTest {
    private static final String TRANSACTION_AMOUNT = "5";
    private static final String EXPECTED_TRANSACTION_AMOUNT = "$5.00";

    @Test
    void userCanFindCreatedTransactionInMine() {
        HomePage homePage = loginWithConfiguredUser();
        String note = "UI test transaction " + UUID.randomUUID();

        NewTransactionPage newTransactionPage = homePage.navigateToNewTransaction();
        newTransactionPage.selectFirstUser();
        newTransactionPage.pay(TRANSACTION_AMOUNT, note);

        homePage.navigateHome();
        homePage.selectMineTab();

        TransactionDetailPage transactionDetailPage = homePage.openTransaction(note);

        assertTrue(transactionDetailPage.isTransactionVisible(),
                "Transaction detail should be visible");
        assertTrue(transactionDetailPage.hasNote(note),
                "Transaction note should match the created transaction");
        assertTrue(transactionDetailPage.hasAmount(EXPECTED_TRANSACTION_AMOUNT),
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
