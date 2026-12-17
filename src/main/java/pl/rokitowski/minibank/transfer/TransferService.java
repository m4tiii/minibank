package pl.rokitowski.minibank.transfer;

import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.rokitowski.minibank.account.Account;
import pl.rokitowski.minibank.account.AccountNotFoundException;
import pl.rokitowski.minibank.account.AccountRepository;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    @Transactional
    public TransferResponse transfer(TransferRequest transferRequest, UUID idempotencyKey, UUID ownerId) {

        if (transferRequest.fromAccountId().equals(transferRequest.toAccountId())) {
            throw new SameAccountException(transferRequest.fromAccountId(), transferRequest.toAccountId());
        }
        Account fromAccount;
        Account toAccount;

        if (transferRequest.fromAccountId().compareTo(transferRequest.toAccountId()) > 0) {
            toAccount = accountRepository.findAccountById(transferRequest.toAccountId()).orElseThrow(() -> new AccountNotFoundException(transferRequest.toAccountId()));
            fromAccount = accountRepository.findAccountById(transferRequest.fromAccountId()).orElseThrow(() -> new AccountNotFoundException(transferRequest.fromAccountId()));
        } else {
            fromAccount = accountRepository.findAccountById(transferRequest.fromAccountId()).orElseThrow(() -> new AccountNotFoundException(transferRequest.fromAccountId()));
            toAccount = accountRepository.findAccountById(transferRequest.toAccountId()).orElseThrow(() -> new AccountNotFoundException(transferRequest.toAccountId()));
        }

        if (!fromAccount.isOwnedBy(ownerId)) {
            throw new AccountNotFoundException(fromAccount.getId());
        }

        TransferResponse t = getTransferResponse(transferRequest, idempotencyKey);
        if (t != null) return t;

        if (!fromAccount.getCurrency().equals(toAccount.getCurrency())) {
            throw new DifferentCurrencyException(fromAccount.getCurrency(), toAccount.getCurrency());
        }

        fromAccount.withdraw(transferRequest.amount());
        toAccount.deposit(transferRequest.amount());

        Transfer transferEntity = transferRepository.save(new Transfer(fromAccount.getId(), toAccount.getId(), transferRequest.amount(), fromAccount.getCurrency(), "COMPLETED", idempotencyKey));

        ledgerEntryRepository.save(new LedgerEntry(fromAccount.getId(), transferEntity.getId(), transferRequest.amount(), LedgerDirection.DEBIT));
        ledgerEntryRepository.save(new LedgerEntry(toAccount.getId(), transferEntity.getId(), transferRequest.amount(), LedgerDirection.CREDIT));

        return new TransferResponse(fromAccount.getId(), toAccount.getId(), transferRequest.amount(), fromAccount.getCurrency(), transferEntity.getId());
    }

    private @Nullable TransferResponse getTransferResponse(TransferRequest transferRequest, UUID idempotencyKey) {
        Optional<Transfer> existing = transferRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            Transfer t = existing.get();
            boolean samePayload =
                    t.getFromAccountId().equals(transferRequest.fromAccountId())
                            && t.getToAccountId().equals(transferRequest.toAccountId())
                            && t.getAmount().compareTo(transferRequest.amount()) == 0;
            if (!samePayload) {
                throw new ExistingIdempotencyKeyException(idempotencyKey);
            }
            return new TransferResponse(t.getFromAccountId(), t.getToAccountId(), t.getAmount(), t.getCurrency(), t.getId());
        }
        return null;
    }
}
