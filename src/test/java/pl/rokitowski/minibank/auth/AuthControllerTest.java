package pl.rokitowski.minibank.auth;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pl.rokitowski.minibank.BaseIntegrationTest;
import pl.rokitowski.minibank.user.User;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class AuthControllerTest extends BaseIntegrationTest {

    @Autowired
    MockMvc mockMvc;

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
}
