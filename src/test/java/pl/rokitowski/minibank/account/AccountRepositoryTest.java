package pl.rokitowski.minibank.account;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import pl.rokitowski.minibank.TestcontainersConfiguration;
import pl.rokitowski.minibank.user.User;
import pl.rokitowski.minibank.user.UserRepository;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class AccountRepositoryTest {
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private UserRepository userRepository;

    @PersistenceContext
    private EntityManager em;

    @Test
    void savesAndReadsAccount(){
        User user = userRepository.saveAndFlush(new User("repo@test.pl", "hash"));
        Account saved = accountRepository.saveAndFlush(new Account("PLN", user.getId()));
        em.clear();

        Account found = accountRepository.findById(saved.getId()).orElseThrow();

        assertThat(found.getCurrency()).isEqualTo("PLN");
        assertThat(found.getBalance()).isEqualByComparingTo("0");
        assertThat(found.getVersion()).isEqualTo(0L);
        assertThat(found.getCreatedAt()).isNotNull();
    }
}
