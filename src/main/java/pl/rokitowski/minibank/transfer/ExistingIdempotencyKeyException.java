package pl.rokitowski.minibank.transfer;

import java.util.UUID;

public class ExistingIdempotencyKeyException extends RuntimeException {
    public ExistingIdempotencyKeyException(UUID idempotencyKey) {
        super("Idempotency key: " + idempotencyKey + " already exists");
    }
}
