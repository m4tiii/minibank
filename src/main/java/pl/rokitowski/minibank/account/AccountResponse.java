package pl.rokitowski.minibank.account;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AccountResponse(
        UUID id,
        String currency,
        BigDecimal balance,
        Instant createdAt
) {
    static AccountResponse from(Account account){
        return new AccountResponse(
                account.getId(),
                account.getCurrency(),
                account.getBalance(),
                account.getCreatedAt()
        );
    }
}
