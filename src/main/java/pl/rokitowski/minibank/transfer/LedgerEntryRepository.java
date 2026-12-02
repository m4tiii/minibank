package pl.rokitowski.minibank.transfer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {
    List<LedgerEntry> findAllByTransferId(UUID transferId);

    List<LedgerEntry> findAllByAccountId(UUID accountId);
}
