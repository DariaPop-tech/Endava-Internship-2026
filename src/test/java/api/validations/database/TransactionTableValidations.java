package api.validations.database;

import framework.databaseUtils.model.TransactionRow;
import org.assertj.core.api.SoftAssertions;

import java.util.List;

public class TransactionTableValidations extends CommonValidations {

    public static void validateTableRows(List<TransactionRow> transactionRowList, int expectedCount, long transactionAmountInCents, String description, String senderId, String receiverId) {
        org.junit.jupiter.api.Assertions.assertEquals(expectedCount, transactionRowList.size(),
                "Incorrect transaction row count for sender");
        SoftAssertions softlyDatabaseTransactionValidation = new SoftAssertions();
        transactionRowList.forEach(transactionRow -> {
            validateCommonFields(transactionRow, softlyDatabaseTransactionValidation);
            softlyDatabaseTransactionValidation.assertThat(transactionRow.getAmount()).as("Transaction amount").isEqualTo(transactionAmountInCents);
            softlyDatabaseTransactionValidation.assertThat(transactionRow.getDescription()).as("Transaction description").isEqualTo(description);
            softlyDatabaseTransactionValidation.assertThat(transactionRow.getStatus()).as("Transaction status").isEqualTo("complete");
            softlyDatabaseTransactionValidation.assertThat(transactionRow.getSenderId()).as("Transaction sender ID").isEqualTo(senderId);
            softlyDatabaseTransactionValidation.assertThat(transactionRow.getReceiverId()).as("Transaction receiver ID").isEqualTo(receiverId);
        });
        softlyDatabaseTransactionValidation.assertAll();
    }
}
