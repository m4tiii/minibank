package pl.rokitowski.minibank.account;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import pl.rokitowski.minibank.auth.JwtService;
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
    public ResponseEntity<AccountResponse> createAccount(
            @RequestBody @Valid CreateAccountRequest createAccountRequest,
            @AuthenticationPrincipal Jwt jwt
    ) {
        AccountResponse account = accountService.createAccount(createAccountRequest, JwtService.extractUserId(jwt));
        return ResponseEntity.created(URI.create("/accounts/" + account.id())).body(account);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccountById(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(accountService.getAccountById(id, JwtService.extractUserId(jwt)));
    }

    @PostMapping("/{id}/deposits")
    public ResponseEntity<AccountResponse> deposit(
            @PathVariable UUID id,
            @RequestBody @Valid DepositRequest depositRequest,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(accountService.deposit(id, JwtService.extractUserId(jwt), depositRequest.amount()));
    }

    @PostMapping("/{id}/withdrawals")
    public ResponseEntity<AccountResponse> withdraw(
            @PathVariable UUID id,
            @RequestBody @Valid DepositRequest withdrawRequest,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(accountService.withdraw(id, JwtService.extractUserId(jwt), withdrawRequest.amount()));
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<PageResponse<TransactionResponse>> transactionHistory(
            @PathVariable UUID id,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(accountService.getTransactionsHistory(id, JwtService.extractUserId(jwt), pageable));
    }
}
