package pl.rokitowski.minibank;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import pl.rokitowski.minibank.account.Account;
import pl.rokitowski.minibank.account.AccountRepository;
import pl.rokitowski.minibank.transfer.LedgerEntryRepository;
import pl.rokitowski.minibank.transfer.TransferRepository;
import pl.rokitowski.minibank.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class BaseIntegrationTest {

    @Autowired
    protected AccountRepository accountRepository;

    @Autowired
    protected TransferRepository transferRepository;

    @Autowired
    protected LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    protected UserRepository userRepository;

    @BeforeEach
    void cleanDatabase() {
        ledgerEntryRepository.deleteAll();
        transferRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();
    }

    protected Account save(AccountBuilder builder) {
        return accountRepository.save(builder.build());
    }
}
