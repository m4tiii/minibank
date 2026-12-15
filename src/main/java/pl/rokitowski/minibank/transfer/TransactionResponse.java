package pl.rokitowski.minibank.transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        UUID transferId,
        LedgerDirection direction,
        BigDecimal amount,
        String currency,
        UUID counterpartyAccountId,
        Instant createdAt
) {}
