package api.validations.database;

import api.utils.DateUtils;
import framework.databaseUtils.model.CommentRow;
import org.assertj.core.api.SoftAssertions;

public class CommentTableValidations {

    public void validateTableRow(CommentRow commentRow, String expectedUserId, String expectedComment) {
        SoftAssertions softAssertions = new SoftAssertions();
        softAssertions.assertThat(commentRow.getId()).as("ID").isNotNull();
        softAssertions.assertThat(commentRow.getUuid()).as("UUID").isNotNull();
        softAssertions.assertThat(commentRow.getUserId()).as("User ID").isEqualTo(expectedUserId);
        softAssertions.assertThat(commentRow.getTransactionId()).as("Transaction ID").isNotNull();
        softAssertions.assertThat(commentRow.getContent()).as("Content").isEqualTo(expectedComment);
        softAssertions.assertThat(DateUtils.isDateWithinToleranceFromNow(commentRow.getCreatedAt(), 50)).as("Created Date").isTrue();
        softAssertions.assertThat(DateUtils.isDateWithinToleranceFromNow(commentRow.getModifiedAt(), 50)).as("Modified Date").isTrue();
        softAssertions.assertAll();
    }
}
