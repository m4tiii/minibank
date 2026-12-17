package pl.rokitowski.minibank.transfer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {
    List<LedgerEntry> findAllByTransferId(UUID transferId);

    List<LedgerEntry> findAllByAccountId(UUID accountId);

    @Query("""
                select new pl.rokitowski.minibank.transfer.TransactionResponse(
                        le.id,
                        le.transferId,
                        le.direction,
                        le.amount,
                        t.currency,
                        case when le.direction = pl.rokitowski.minibank.transfer.LedgerDirection.DEBIT
                            then t.toAccountId
                            else t.fromAccountId end,
                        le.createdAt
                    )
                from LedgerEntry le
                join Transfer t on t.id = le.transferId
                where le.accountId = :accountId
            """)
    Page<TransactionResponse> findHistoryByAccountId(UUID accountId, Pageable pageable);
}
