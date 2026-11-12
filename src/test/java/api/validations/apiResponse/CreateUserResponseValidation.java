package api.validations.apiResponse;

import api.model.response.CreateUserResponse;
import framework.apiConfigs.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class CreateUserResponseValidation {

    public static void validateResponse(CreateUserResponse createUserResponse) {
        assertEquals(HttpStatus.CREATED.getCode(), createUserResponse.getStatusCode(),
                "Incorrect sender account creation status code");
        assertNotNull(createUserResponse.getUser(), "Created sender account was not returned");
    }
}
