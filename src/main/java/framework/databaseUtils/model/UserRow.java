package framework.databaseUtils.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserRow {
    private String id;
    private String uuid;
    private String firstName;
    private String lastName;
    private String username;
    private String password;
    private String email;
    private String phoneNumber;
    private String avatar;
    private String defaultPrivacyLevel;
    private Long balance;
    private String createdAt;
    private String modifiedAt;
}
