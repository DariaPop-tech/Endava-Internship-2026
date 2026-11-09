package framework.databaseUtils.model.database;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseNotification {
    private String id;
    private String uuid;
    private String userId;
    private String transactionId;
    private Boolean isRead;
    private String status;
    private String likeId;
    private String commentId;
    private String createdAt;
    private String modifiedAt;
}
