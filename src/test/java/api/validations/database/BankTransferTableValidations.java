package api.validations.database;

import api.utils.DateUtils;
import framework.databaseUtils.model.BankTransferRow;
import org.assertj.core.api.SoftAssertions;

public class BankTransferTableValidations {

    public void validateTableRow(BankTransferRow bankTransferRow, String expectedUserId, String expectedTransactionId, Long expectedAmount, String expectedType, String expectedSourceBankAccountId) {
        SoftAssertions softAssertions = new SoftAssertions();
        softAssertions.assertThat(bankTransferRow.getId()).as("ID").isNotNull();
        softAssertions.assertThat(bankTransferRow.getUuid()).as("UUID").isNotNull();
        softAssertions.assertThat(bankTransferRow.getUserId()).as("User ID").isEqualTo(expectedUserId);
        softAssertions.assertThat(bankTransferRow.getTransactionId()).as("Transaction ID").isEqualTo(expectedTransactionId);
        softAssertions.assertThat(bankTransferRow.getAmount()).as("Amount").isEqualTo(expectedAmount);
        softAssertions.assertThat(bankTransferRow.getType()).as("Type").isEqualTo(expectedType);
        softAssertions.assertThat(bankTransferRow.getSource()).as("Source").isEqualTo(expectedSourceBankAccountId);
        softAssertions.assertThat(DateUtils.isDateWithinToleranceFromNow(bankTransferRow.getCreatedAt(), 50)).as("Created at").isTrue();
        softAssertions.assertThat(DateUtils.isDateWithinToleranceFromNow(bankTransferRow.getModifiedAt(), 50)).as("Modified at").isTrue();
        softAssertions.assertAll();
    }
}
