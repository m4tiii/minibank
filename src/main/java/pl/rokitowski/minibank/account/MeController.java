package pl.rokitowski.minibank.account;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.rokitowski.minibank.auth.JwtService;

import java.util.List;

@RestController
@RequestMapping("/me/accounts")
@RequiredArgsConstructor
public class MeController {

    private final AccountService accountService;

    @GetMapping
    public ResponseEntity<List<AccountResponse>> getOwnerAccounts(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(accountService.getOwnerAccounts(JwtService.extractUserId(jwt)));
    }
}
