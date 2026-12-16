package pl.rokitowski.minibank.auth;


import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.rokitowski.minibank.user.EmailAlreadyExistsException;
import pl.rokitowski.minibank.user.User;
import pl.rokitowski.minibank.user.UserRepository;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public RegisterResponse register(RegisterRequest registerRequest) {

        String email = registerRequest.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }

        User user;
        try {
            user = userRepository.saveAndFlush(
                    new User(
                            email,
                            passwordEncoder.encode(registerRequest.password())
                    )
            );
        } catch (DataIntegrityViolationException e) {
            throw new EmailAlreadyExistsException(email);
        }

        return new RegisterResponse(user.getId(), user.getEmail(), user.getCreatedAt());
    }
}
