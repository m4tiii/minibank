package pl.rokitowski.minibank.transfer;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/transfers")
public class TransferController {
    private final TransferService transferService;

    @PostMapping
    public ResponseEntity<TransferResponse> transfer(
            @Valid @RequestBody TransferRequest transferRequest,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey
    ){
        TransferResponse response = transferService.transfer(transferRequest, idempotencyKey);
        return ResponseEntity.created(
                URI.create("/transfers/" + response.transferId())
        ).body(response);
    }
}
