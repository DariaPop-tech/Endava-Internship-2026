package api.model.response;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class DeleteBankAccountResponse {
    private Payload data;

    @Data
    @NoArgsConstructor
    public static class Payload {
        private boolean deleteBankAccount;
    }
}
