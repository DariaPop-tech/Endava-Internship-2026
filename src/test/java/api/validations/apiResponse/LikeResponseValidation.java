package api.validations.apiresponse;

import api.model.response.LikeResponse;
import framework.apiConfigs.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LikeResponseValidation {

    public static void validateResponse(LikeResponse likeResponse){
        assertEquals(HttpStatus.OK.getCode(), likeResponse.getStatusCode(),
                "Incorrect like status code");
    }

}
