package pl.rokitowski.minibank.transfer;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.rokitowski.minibank.BaseIntegrationTest;
import pl.rokitowski.minibank.account.Account;
import pl.rokitowski.minibank.account.InsufficientFundsException;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static pl.rokitowski.minibank.AccountBuilder.anAccount;

public class TransferConcurrencyTest extends BaseIntegrationTest {

    @Autowired
    private TransferService transferService;

    @Test
    void onlyOneOfTwoConcurrentTransfersSucceeds() throws Exception {
        // Arrange
        Account from = save(anAccount().withBalance("100.00"));
        Account to = save(anAccount());

        TransferRequest request = new TransferRequest(from.getId(), to.getId(), new BigDecimal("70.00"));

        int threads = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        ConcurrentLinkedQueue<RuntimeException> failures = new ConcurrentLinkedQueue<>();

        // Act
        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    transferService.transfer(request, UUID.randomUUID(), defaultUser.getId());
                    successes.incrementAndGet();
                } catch (RuntimeException e) {
                    failures.add(e);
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
        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(successes.get()).isEqualTo(1);
        assertThat(failures).singleElement().isInstanceOf(InsufficientFundsException.class);
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("30.00");
        assertThat(toReloaded.getBalance()).isEqualByComparingTo("70.00");
        assertThat(transferRepository.count()).isEqualTo(1);
        assertThat(ledgerEntryRepository.count()).isEqualTo(2);

    }

    @RepeatedTest(10)
    void idempotencyTest() throws Exception {
        // Arrange
        Account from = save(anAccount().withBalance("100.00"));
        Account to = save(anAccount());

        TransferRequest request = new TransferRequest(from.getId(), to.getId(), new BigDecimal("70.00"));
        UUID key = UUID.randomUUID();

        int threads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        ConcurrentLinkedQueue<TransferResponse> successes = new ConcurrentLinkedQueue<>();
        ConcurrentLinkedQueue<RuntimeException> failures = new ConcurrentLinkedQueue<>();

        // Act
        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    successes.add(transferService.transfer(request, key, defaultUser.getId()));
                } catch (RuntimeException e) {
                    failures.add(e);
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
        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(successes).isNotEmpty();
        assertThat(successes).extracting(TransferResponse::transferId).containsOnly(successes.peek().transferId());
        assertThat(successes.size() + failures.size()).isEqualTo(threads);
        assertThat(failures).hasSize(0);

        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("30.00");
        assertThat(toReloaded.getBalance()).isEqualByComparingTo("70.00");
        assertThat(transferRepository.count()).isEqualTo(1);
        assertThat(ledgerEntryRepository.count()).isEqualTo(2);

    }


    @Test
    void allOfTwoConcurrentTransfersSucceeds() throws Exception {
        // Arrange
        Account from = save(anAccount().withBalance("200.00"));
        Account to = save(anAccount());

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
                    transferService.transfer(request, UUID.randomUUID(), defaultUser.getId());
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
        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(successes.get()).isEqualTo(2);
        assertThat(failures.get()).isEqualTo(0);
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("60.00");
        assertThat(toReloaded.getBalance()).isEqualByComparingTo("140.00");
        assertThat(transferRepository.count()).isEqualTo(2L);
        assertThat(ledgerEntryRepository.count()).isEqualTo(4L);

    }


    @RepeatedTest(10)
    void twoWayConcurrentAccountsTransferShouldSuccess() throws Exception {
        // Arrange
        Account from = save(anAccount().withBalance("200.00"));
        Account to = save(anAccount().withBalance("100"));

        TransferRequest request = new TransferRequest(from.getId(), to.getId(), new BigDecimal("70.00"));
        TransferRequest request2 = new TransferRequest(to.getId(), from.getId(), new BigDecimal("70.00"));
        TransferRequest[] requests = new TransferRequest[]{request, request2};

        int threads = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger failures = new AtomicInteger();

        // Act
        for (int i = 0; i < threads; i++) {
            int finalI = i;
            executor.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    transferService.transfer(requests[finalI], UUID.randomUUID(), defaultUser.getId());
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
        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(successes.get()).isEqualTo(2);
        assertThat(failures.get()).isEqualTo(0);
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("200.00");
        assertThat(toReloaded.getBalance()).isEqualByComparingTo("100.00");
        assertThat(transferRepository.count()).isEqualTo(2L);
        assertThat(ledgerEntryRepository.count()).isEqualTo(4L);

    }
}
