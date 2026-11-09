package framework.databaseUtils.model.database;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseComment {
    private String id;
    private String uuid;
    private String content;
    private String userId;
    private String transactionId;
    private String createdAt;
    private String modifiedAt;
}
