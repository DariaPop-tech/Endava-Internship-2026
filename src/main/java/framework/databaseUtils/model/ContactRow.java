package framework.databaseUtils.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContactRow {
    private String id;
    private String uuid;
    private String userId;
    private String contactUserId;
    private String createdAt;
    private String modifiedAt;
}
