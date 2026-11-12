package api.validations.apiResponse;

import api.model.response.LoginResponse;
import framework.apiConfigs.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class LoginResponseValidation {

    public static void validateResponse(LoginResponse loginResponse) {
        assertEquals(HttpStatus.OK.getCode(), loginResponse.getStatusCode(),
                "Incorrect login status code");
        assertNotNull(loginResponse.getUser(), "Login response did not contain a user");
    }
}
