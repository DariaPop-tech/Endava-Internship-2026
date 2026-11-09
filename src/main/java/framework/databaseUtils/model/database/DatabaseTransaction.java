package framework.databaseUtils.model.database;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseTransaction {
    private String id;
    private String uuid;
    private String source;
    private Long amount;
    private String description;
    private String privacyLevel;
    private String receiverId;
    private String senderId;
    private Long balanceAtCompletion;
    private String status;
    private String requestStatus;
    private String requestResolvedAt;
    private String createdAt;
    private String modifiedAt;
}
