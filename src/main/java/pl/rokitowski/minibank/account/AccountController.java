package pl.rokitowski.minibank.account;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.rokitowski.minibank.common.PageResponse;
import pl.rokitowski.minibank.transfer.TransactionResponse;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@RequestBody @Valid CreateAccountRequest createAccountRequest) {
        AccountResponse account = accountService.createAccount(createAccountRequest);
        return ResponseEntity.created(URI.create("/accounts/" + account.id())).body(account);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccountById(@PathVariable UUID id) {
        return ResponseEntity.ok(accountService.getAccountById(id));
    }

    @PostMapping("/{id}/deposits")
    public ResponseEntity<AccountResponse> deposit(
            @PathVariable UUID id,
            @RequestBody @Valid DepositRequest depositRequest
    ) {
        return ResponseEntity.ok(accountService.deposit(id, depositRequest.amount()));
    }

    @PostMapping("/{id}/withdrawals")
    public ResponseEntity<AccountResponse> withdraw(
            @PathVariable UUID id,
            @RequestBody @Valid DepositRequest withdrawRequest
    ) {
        return ResponseEntity.ok(accountService.withdraw(id, withdrawRequest.amount()));
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<PageResponse<TransactionResponse>> transactionHistory(
            @PathVariable UUID id,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ){
        return ResponseEntity.ok(accountService.getTransactionsHistory(id, pageable));
    }
}
