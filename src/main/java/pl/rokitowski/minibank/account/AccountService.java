package pl.rokitowski.minibank.account;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.rokitowski.minibank.common.PageResponse;
import pl.rokitowski.minibank.transfer.LedgerEntryRepository;
import pl.rokitowski.minibank.transfer.TransactionResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest createAccountRequest, UUID ownerId) {
        Account newAccount = new Account(createAccountRequest.currency(), ownerId);
        Account createdAccount = accountRepository.save(newAccount);
        return AccountResponse.from(createdAccount);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountById(UUID id, UUID ownerId) {
        Account foundAccount = findOwnedAccount(id, ownerId);
        return AccountResponse.from(foundAccount);
    }

    @Transactional
    public AccountResponse deposit(UUID id, UUID ownerId, BigDecimal deposit) {
        Account account = findOwnedAccount(id, ownerId);
        account.deposit(deposit);
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse withdraw(UUID id, UUID ownerId, BigDecimal amount) {
        Account account = findOwnedAccount(id, ownerId);
        account.withdraw(amount);
        return AccountResponse.from(account);
    }


    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> getTransactionsHistory(UUID accountId, UUID ownerId, Pageable pageable) {

        findOwnedAccount(accountId, ownerId);

        if (pageable.getPageSize() > 100) {
            pageable = PageRequest.of(pageable.getPageNumber(), 100, pageable.getSort());
        }

        Page<TransactionResponse> transactionPage = ledgerEntryRepository.findHistoryByAccountId(accountId, pageable);

        return PageResponse.from(transactionPage);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getOwnerAccounts(UUID ownerId) {
        return accountRepository.findAllByOwnerIdOrderByCreatedAtDesc(ownerId)
                .stream()
                .map(AccountResponse::from)
                .toList();
    }

    private Account findOwnedAccount(UUID accountId, UUID ownerId) {
        return accountRepository.findByIdAndOwnerId(accountId, ownerId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }

}
