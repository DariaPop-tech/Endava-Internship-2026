package framework.databaseUtils.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionRow {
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
