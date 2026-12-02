package pl.rokitowski.minibank.transfer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.PessimisticLockingFailureException;
import pl.rokitowski.minibank.TestcontainersConfiguration;
import pl.rokitowski.minibank.account.Account;
import pl.rokitowski.minibank.account.AccountRepository;
import pl.rokitowski.minibank.account.InsufficientFundsException;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import({TestcontainersConfiguration.class})
public class TransferStressTest {
    @Autowired
    AccountRepository accountRepository;
    @Autowired
    TransferService transferService;
    @Autowired
    TransferRepository transferRepository;
    @Autowired
    LedgerEntryRepository ledgerEntryRepository;

    @BeforeEach
    void setUp(){
        ledgerEntryRepository.deleteAll();
        transferRepository.deleteAll();
        accountRepository.deleteAll();
    }

    @RepeatedTest(100)
    void stressTest() throws Exception {

        //Arrange
        long seed = System.nanoTime();
        Random random = new Random(seed);
        List<Account> accounts = Arrays.asList(
                new Account("PLN"),
                new Account("PLN"),
                new Account("PLN"),
                new Account("PLN"),
                new Account("PLN")
        );
        for (Account account : accounts) {
            account.deposit(new BigDecimal("200"));
        }
        accounts = accountRepository.saveAll(accounts);

        long t0 = System.nanoTime();
        int threads = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        ConcurrentLinkedQueue<RuntimeException> failures = new ConcurrentLinkedQueue<>();
        List<TransferRequest> requests = new ArrayList<>();

        for (int i = 0; i < threads; i++) {

            UUID first = accounts.get(random.nextInt(5)).getId();
            UUID second = null;

            do{
                second = accounts.get(random.nextInt(5)).getId();
            }while(first.equals(second));

            requests.add(
                    new TransferRequest(
                            first,
                            second,
                            new BigDecimal(random.nextInt(1,100))
                    )
            );
        }

        for (int i = 0; i < threads; i++) {
            int finalI = i;
            executor.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    transferService.transfer(requests.get(finalI), UUID.randomUUID());
                    success.incrementAndGet();
                } catch (RuntimeException e) {
                    failures.add(e);
                }
                return null;
            });
        }

        ready.await();
        start.countDown();
        executor.shutdown();

        assertThat(executor.awaitTermination(50, TimeUnit.SECONDS)).isTrue();
        System.out.println((System.nanoTime() - t0) / 1_000_000 + " ms");
        assertThat(success.get() + failures.size()).isEqualTo(50);
        accounts = accountRepository.findAll();
        BigDecimal sum = new BigDecimal("0");
        for (Account account : accounts){
            assertThat(account.getBalance()).isNotNegative();
            sum = sum.add(account.getBalance());
        }
        assertThat(new BigDecimal(1000)).isEqualByComparingTo(sum);
        assertThat(ledgerEntryRepository.count()).isEqualTo(success.get()* 2L);
        assertThat(transferRepository.count()).isEqualTo(success.get());

        assertThat(failures)
                .as("seed = " + seed)
                .allSatisfy(e -> assertThat(e).isInstanceOfAny(InsufficientFundsException.class, CannotAcquireLockException.class, PessimisticLockingFailureException.class));

        for (Account account : accounts){
            List<LedgerEntry> ledgerEntries = ledgerEntryRepository.findAllByAccountId(account.getId());
            BigDecimal balance = account.getBalance();
            for (LedgerEntry ledgerEntry : ledgerEntries){
                if(ledgerEntry.getDirection().equals(LedgerDirection.DEBIT)){
                    balance = balance.add(ledgerEntry.getAmount());
                }else{
                    balance = balance.subtract(ledgerEntry.getAmount());
                }
            }
            assertThat(balance).isEqualByComparingTo(new BigDecimal(200));
        }

    }
}
