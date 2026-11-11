package framework.databaseUtils.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LikeRow {
    private String id;
    private String uuid;
    private String userId;
    private String likeId;
    private Boolean isRead;
    private String transactionId;
    private String createdAt;
    private String modifiedAt;
}
