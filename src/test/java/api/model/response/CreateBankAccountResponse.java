package api.model.response;

import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data
@NoArgsConstructor
public class CreateBankAccountResponse {
    private Data data;

    @NoArgsConstructor
    public static class Data {
        @Getter
        @Setter
        private BankAccount createBankAccount;
    }
}
