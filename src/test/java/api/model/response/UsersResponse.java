package api.model.response;

import lombok.Data;

import java.util.List;

@Data
public class UsersResponse {
    private List<User> results;

}
