package pl.rokitowski.minibank.account;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.rokitowski.minibank.transfer.LedgerEntryRepository;
import pl.rokitowski.minibank.common.PageResponse;
import pl.rokitowski.minibank.transfer.TransactionResponse;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest createAccountRequest) {
        Account newAccount = new Account(createAccountRequest.currency());
        Account createdAccount = accountRepository.save(newAccount);
        return AccountResponse.from(createdAccount);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountById(UUID id) {
        Account foundAccount = accountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
        return AccountResponse.from(foundAccount);
    }

    @Transactional
    public AccountResponse deposit(UUID id, BigDecimal deposit) {
        Account account = accountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
        account.deposit(deposit);
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse withdraw(UUID id, BigDecimal amount) {
        Account account = accountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
        account.withdraw(amount);
        return AccountResponse.from(account);
    }


    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> getTransactionsHistory(UUID accountId, Pageable pageable){

        if(!accountRepository.existsById(accountId)){
            throw new AccountNotFoundException(accountId);
        }

        if (pageable.getPageSize() > 100){
            pageable = PageRequest.of(pageable.getPageNumber(), 100, pageable.getSort());
        }

        Page<TransactionResponse> transactionPage = ledgerEntryRepository.findHistoryByAccountId(accountId, pageable);

        return PageResponse.from(transactionPage);
    }

}
