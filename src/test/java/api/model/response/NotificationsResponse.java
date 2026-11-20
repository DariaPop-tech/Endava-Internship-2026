package api.model.response;

import lombok.Data;

import java.util.List;

@Data
public class NotificationsResponse {
    private transient int statusCode;
    private List<Notification> results;
}
