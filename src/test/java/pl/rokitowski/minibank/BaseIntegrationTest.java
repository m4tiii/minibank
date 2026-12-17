package pl.rokitowski.minibank;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pl.rokitowski.minibank.account.Account;
import pl.rokitowski.minibank.account.AccountRepository;
import pl.rokitowski.minibank.transfer.LedgerEntryRepository;
import pl.rokitowski.minibank.transfer.TransferRepository;
import pl.rokitowski.minibank.user.User;
import pl.rokitowski.minibank.user.UserRepository;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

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

    protected User defaultUser;

    @BeforeEach
    void cleanDatabase() {
        ledgerEntryRepository.deleteAll();
        transferRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();
        defaultUser = saveUser("default@minibank.test");
    }

    protected User saveUser(String email) {
        return userRepository.save(new User(email, "hashed-password"));
    }

    protected Account save(AccountBuilder builder) {
        if (builder.getOwnerId() == null) {
            builder.withOwnerId(defaultUser.getId());
        }
        return accountRepository.save(builder.build());
    }

    protected RequestPostProcessor jwtFor(UUID userId) {
        return jwt().jwt(j -> j.subject(userId.toString()));
    }

    protected RequestPostProcessor jwtFor(User user) {
        return jwtFor(user.getId());
    }
}
