package api.validations.database;

import api.utils.DateUtils;
import framework.databaseUtils.model.LikeRow;
import org.assertj.core.api.SoftAssertions;

public class LikeTableVerifications {

    public void validateTableRow(LikeRow likeRow, String userId, String transactionId) {
        SoftAssertions softAssertions = new SoftAssertions();
        softAssertions.assertThat(likeRow.getId()).as("ID").isNotNull();
        softAssertions.assertThat(likeRow.getUuid()).as("UUID").isNotNull();
        softAssertions.assertThat(likeRow.getUserId()).as("User ID").isEqualTo(userId);
        softAssertions.assertThat(likeRow.getLikeId()).as("Like ID").isNotNull();
        softAssertions.assertThat(likeRow.getTransactionId()).as("Transaction ID").isEqualTo(transactionId);
        softAssertions.assertThat(likeRow.getIsRead()).as("Is Read").isEqualTo(Boolean.FALSE);
        softAssertions.assertThat(DateUtils.isDateWithinToleranceFromNow(likeRow.getCreatedAt(),60)).as("Created at").isEqualTo(Boolean.TRUE);
        softAssertions.assertThat(DateUtils.isDateWithinToleranceFromNow(likeRow.getModifiedAt(),60)).as("Modified at").isEqualTo(Boolean.TRUE);
        softAssertions.assertAll();
    }
}
