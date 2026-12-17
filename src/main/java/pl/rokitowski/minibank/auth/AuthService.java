package pl.rokitowski.minibank.auth;


import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.rokitowski.minibank.config.JwtProperties;
import pl.rokitowski.minibank.user.EmailAlreadyExistsException;
import pl.rokitowski.minibank.user.User;
import pl.rokitowski.minibank.user.UserRepository;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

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

    public LoginResponse login(LoginRequest request){
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email).orElseThrow(InvalidCredentialsException::new);

        if(!passwordEncoder.matches(request.password(), user.getPasswordHash())){
            throw new InvalidCredentialsException();
        }

        String token = jwtService.generateToken(user);
        return new LoginResponse(token, "Bearer", jwtProperties.expirationMinutes()*60);
    }
}
