package pl.rokitowski.minibank.transfer;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequiredArgsConstructor
@RequestMapping("/transfers")
public class TransferController  {
    private final TransferService transferService;

    @PostMapping
    public ResponseEntity<TransferResponse> transfer(@Valid @RequestBody TransferRequest transferRequest) {
        TransferResponse response = transferService.transfer(transferRequest);
        return ResponseEntity.created(URI.create("/transfers/" + response.transferId())).body(response);
    }
}
