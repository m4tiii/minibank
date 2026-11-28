package pl.rokitowski.minibank.transfer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TransferRepository extends JpaRepository<UUID, Transfer> {
}
