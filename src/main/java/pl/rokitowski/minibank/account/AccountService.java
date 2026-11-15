package pl.rokitowski.minibank.account;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;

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

}
