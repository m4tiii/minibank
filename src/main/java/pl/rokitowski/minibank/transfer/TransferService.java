package pl.rokitowski.minibank.transfer;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.rokitowski.minibank.account.Account;
import pl.rokitowski.minibank.account.AccountNotFoundException;
import pl.rokitowski.minibank.account.AccountRepository;

@Service
@RequiredArgsConstructor
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    @Transactional
    public TransferResponse transfer(TransferRequest transferRequest) {
        if (transferRequest.fromAccountId().equals(transferRequest.toAccountId())) {
            throw new SameAccountException(transferRequest.fromAccountId(), transferRequest.toAccountId());
        }

        Account fromAccount = accountRepository.findById(transferRequest.fromAccountId()).orElseThrow(() -> new AccountNotFoundException(transferRequest.fromAccountId()));
        Account toAccount = accountRepository.findById(transferRequest.toAccountId()).orElseThrow(() -> new AccountNotFoundException(transferRequest.toAccountId()));

        if (!fromAccount.getCurrency().equals(toAccount.getCurrency())) {
            throw new DifferentCurrencyException(fromAccount.getCurrency(), toAccount.getCurrency());
        }

        fromAccount.withdraw(transferRequest.amount());
        toAccount.deposit(transferRequest.amount());

        Transfer transferEntity = transferRepository.save(new Transfer(fromAccount.getId(), toAccount.getId(), transferRequest.amount(), fromAccount.getCurrency(), "COMPLETED"));

        ledgerEntryRepository.save(new LedgerEntry(fromAccount.getId(), transferEntity.getId(), transferRequest.amount(), LedgerDirection.DEBIT));
        ledgerEntryRepository.save(new LedgerEntry(toAccount.getId(), transferEntity.getId(), transferRequest.amount(), LedgerDirection.CREDIT));

        return new TransferResponse(fromAccount.getId(), toAccount.getId(), transferRequest.amount(), fromAccount.getCurrency(), transferEntity.getId());
    }
}
