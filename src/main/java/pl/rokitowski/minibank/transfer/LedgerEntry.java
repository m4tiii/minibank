package pl.rokitowski.minibank.transfer;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pl.rokitowski.minibank.account.InvalidAmountException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "ledger_entry")
public class LedgerEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "account_id", nullable = false, updatable = false)
    private UUID accountId;

    @Column(name = "transfer_id", nullable = false, updatable = false)
    private UUID transferId;

    @Column(name = "amount", nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 10, updatable = false)
    private LedgerDirection direction;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public LedgerEntry(UUID accountId, UUID transferId, BigDecimal amount, LedgerDirection direction) {
        Objects.requireNonNull(accountId);
        this.accountId = accountId;

        Objects.requireNonNull(transferId);
        this.transferId = transferId;

        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 1 || amount.stripTrailingZeros().scale() > 2) {
            throw new InvalidAmountException(amount);
        }
        this.amount = amount;

        Objects.requireNonNull(direction);
        this.direction = direction;

        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
