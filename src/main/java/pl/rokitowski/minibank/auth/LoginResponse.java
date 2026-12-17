package pl.rokitowski.minibank.auth;

public record LoginResponse (
        String accessToken,
        String tokenType,
        long expiresInSeconds
)
{}
