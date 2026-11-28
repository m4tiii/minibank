package pl.rokitowski.minibank.transfer;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferResponse(UUID fromAccountId,
                               UUID toAccountId,
                               BigDecimal amount,
                               String currency,
                               UUID transferId
) {
}
