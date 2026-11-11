package api.validations.database;

import framework.databaseUtils.model.NotificationRow;
import org.assertj.core.api.SoftAssertions;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class NotificationTableVerifications {

    public static void validateTableRows(List<NotificationRow> notificationRowList, String receiverId, Set<String> expectedTransactionIds, Set<String> likedTransactionIds) {
        assertEquals(expectedTransactionIds.size() + likedTransactionIds.size(), notificationRowList.size(),
                "Incorrect notification row count for receiver");
        Set<String> actualTransactionIds = notificationRowList.stream()
                .map(NotificationRow::getTransactionId)
                .collect(Collectors.toSet());
        assertEquals(expectedTransactionIds, actualTransactionIds,
                "Notification transaction IDs did not match the created transactions");
        SoftAssertions verifyNotificationTable = new SoftAssertions();
        notificationRowList.forEach(notificationRow -> {
            verifyNotificationTable.assertThat(notificationRow.getId()).as("Notification ID").isNotBlank();
            verifyNotificationTable.assertThat(notificationRow.getUserId()).as("User ID").isEqualTo(receiverId);
            verifyNotificationTable.assertThat(notificationRow.getTransactionId()).as("Transaction ID").isIn(expectedTransactionIds);


            if (notificationRow.getLikeId() != null && likedTransactionIds.contains(notificationRow.getTransactionId())) {
                verifyNotificationTable.assertThat(notificationRow.getStatus()).as("Transaction status for liked transaction").isNull();
            } else {
                verifyNotificationTable.assertThat(notificationRow.getStatus()).as("Transaction status").isEqualTo("received");
            }

        });
        verifyNotificationTable.assertAll();
    }
}
