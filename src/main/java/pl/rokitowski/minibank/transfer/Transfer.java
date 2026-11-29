package pl.rokitowski.minibank.transfer;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pl.rokitowski.minibank.account.InvalidAmountException;
import pl.rokitowski.minibank.account.InvalidCurrencyException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Currency;
import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "transfer")
public class Transfer {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "from_account_id", nullable = false, updatable = false)
    private UUID fromAccountId;

    @Column(name = "to_account_id", nullable = false, updatable = false)
    private UUID toAccountId;

    @Column(name = "amount", nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3, updatable = false)
    private String currency;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name="idempotency_key", updatable = false)
    private UUID idempotencyKey;

    public Transfer(UUID fromAccountId, UUID toAccountId, BigDecimal amount, String currency, String status, UUID idempotencyKey) {

        Objects.requireNonNull(fromAccountId);
        Objects.requireNonNull(toAccountId);
        if (fromAccountId.equals(toAccountId)) throw new SameAccountException(fromAccountId, toAccountId);
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;

        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 1 || amount.stripTrailingZeros().scale() > 2) {
            throw new InvalidAmountException(amount);
        }
        this.amount = amount;

        Objects.requireNonNull(currency);
        try {
            this.currency = Currency.getInstance(currency).getCurrencyCode();
        } catch (IllegalArgumentException e) {
            throw new InvalidCurrencyException(currency);
        }

        Objects.requireNonNull(status);
        this.status = status;

        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);

        Objects.requireNonNull(idempotencyKey);
        this.idempotencyKey = idempotencyKey;
    }
}
