package pl.rokitowski.minibank.transfer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import pl.rokitowski.minibank.TestcontainersConfiguration;
import pl.rokitowski.minibank.account.Account;
import pl.rokitowski.minibank.account.AccountRepository;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
public class TransferConcurrencyTest {

    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;
    @Autowired
    private TransferRepository transferRepository;
    @Autowired
    private TransferService transferService;

    @BeforeEach
    void setup() {
        ledgerEntryRepository.deleteAll();
        transferRepository.deleteAll();
        accountRepository.deleteAll();
    }

    @Test
    void onlyOneOfTwoConcurrentTransfersSucceeds() throws Exception {
        // Arrange
        Account from = new Account("PLN");
        from.deposit(new BigDecimal("100.00"));
        from = accountRepository.save(from);
        Account to = accountRepository.save(new Account("PLN"));

        TransferRequest request = new TransferRequest(from.getId(), to.getId(), new BigDecimal("70.00"));

        int threads = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger failures = new AtomicInteger();

        // Act
        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    transferService.transfer(request);
                    successes.incrementAndGet();
                } catch (RuntimeException e) {
                    failures.incrementAndGet();
                }
                return null;
            });
        }

        ready.await();
        start.countDown();
        executor.shutdown();
        assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();

        //Assert
        Account fromReloaded = accountRepository.findById(from.getId()).orElseThrow();
        Account toReloaded = accountRepository.findById(from.getId()).orElseThrow();
        assertThat(successes.get()).isEqualTo(1);
        assertThat(failures.get()).isEqualTo(1);
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("30.00");
        assertThat(toReloaded.getBalance()).isEqualByComparingTo("70.00");
        assertThat(transferRepository.count()).isEqualTo(1);
        assertThat(ledgerEntryRepository.count()).isEqualTo(2);


    }
}
