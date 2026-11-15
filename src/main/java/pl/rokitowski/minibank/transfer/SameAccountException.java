package pl.rokitowski.minibank.transfer;

import java.util.UUID;

public class SameAccountException extends RuntimeException {
    public SameAccountException(UUID fromAccountId, UUID toAccountId) {
        super("Account " + fromAccountId + " cannot be same as " + toAccountId);
    }
}
