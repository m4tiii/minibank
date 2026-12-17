package pl.rokitowski.minibank.auth;


import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pl.rokitowski.minibank.BaseIntegrationTest;
import pl.rokitowski.minibank.common.ErrorCode;
import pl.rokitowski.minibank.user.User;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class AuthControllerTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldRegisterProperly() throws Exception {

        String body = """
                {
                    "email": "Jan@Test.pl",
                    "password": "bardzoSilneHaslo123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("jan@test.pl"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        User savedUser = userRepository.findByEmail("jan@test.pl").orElseThrow();
        assertThat(savedUser.getPasswordHash()).isNotEqualTo("bardzoSilneHaslo123");
        assertThat(savedUser.getPasswordHash()).startsWith("$2");
    }

    @Test
    void shouldThrowWhenEmailExists() throws Exception {

        String body = """
                {
                    "email": "Jan@Test.pl",
                    "password": "bardzoSilneHaslo123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void shouldThrowWrongEmail() throws Exception {
        String body = """
                {
                    "email": "JanTest.pl",
                    "password": "bardzoSilneHaslo123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void shouldThrowWhenWeakPassword() throws Exception {
        String body = """
                {
                    "email": "Jan@Test.pl",
                    "password": "123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void shouldLogIn() throws Exception {

        String body = """
                {
                    "email": "Jan@Test.pl",
                    "password": "bardzoSilneHaslo123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("jan@test.pl"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(900));
    }

    @Test
    void shouldThrowWhenNotExistingCredentialsEmail() throws Exception {

        String body = """
                {
                    "email": "Jan@Test.pl",
                    "password": "bardzoSilneHaslo123"
                }
                """;

        String badBody = """
                {
                    "email": "Jan@Test.ple",
                    "password": "bardzoSilneHaslo123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("jan@test.pl"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_CREDENTIALS.toString()));
    }

    @Test
    void shouldThrowWhenBadCredentialsPassword() throws Exception {

        String body = """
                {
                    "email": "Jan@Test.pl",
                    "password": "bardzoSilneHaslo123"
                }
                """;

        String badBody = """
                {
                    "email": "Jan@Test.pl",
                    "password": "bardzoSilneHaslo12345543543"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("jan@test.pl"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_CREDENTIALS.toString()));
    }

    @Test
    void shouldThrowUnauthorizedGet() throws Exception {

        mockMvc.perform(get("/accounts/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldGetWhenAuthorized() throws Exception {

        userRepository.save(new User("jan@test.pl", passwordEncoder.encode("bardzoSilneHaslo123")));

        String body = """
                {
                    "email": "Jan@Test.pl",
                    "password": "bardzoSilneHaslo123"
                }
                """;

        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        String token = JsonPath.read(
                loginResult.getResponse().getContentAsString(),
                "$.accessToken"
        );

        MvcResult accountResult = mockMvc.perform(post("/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currency": "PLN"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String accountId = JsonPath.read(
                accountResult.getResponse().getContentAsString(),
                "$.id"
        );


        mockMvc.perform(get("/accounts/{id}", accountId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void shouldThrowWhenExpired() throws Exception {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(UUID.randomUUID().toString())
                .claim("roles", List.of("USER"))
                .issuedAt(now.minusSeconds(1200))
                .expiresAt(now.minusSeconds(300))
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String expiredToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        mockMvc.perform(get("/accounts/{id}", UUID.randomUUID())
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }
}
