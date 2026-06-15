package pk.aj.pasir_adamczyk_jakub.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import pk.aj.pasir_adamczyk_jakub.dto.LoginDto;
import pk.aj.pasir_adamczyk_jakub.dto.UserDTO;
import pk.aj.pasir_adamczyk_jakub.model.User;
import pk.aj.pasir_adamczyk_jakub.repository.UserRepository;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {
        "app.jwt.secret=mojaMegaBezpiecznaTajnaSekretnaFrazaDoJwtTokenow1234567890ABCDEFTest1234567890"
})
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String TEST_USERNAME = "test_user_integration";
    private static final String TEST_PASSWORD = "SecurePassword123";

    private String generateUniqueEmail() {
        return "test_" + UUID.randomUUID().toString().substring(0, 8) + "@pk.pl";
    }

    private UserDTO createUserDTO(String username, String email, String password) {
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername(username);
        userDTO.setEmail(email);
        userDTO.setPassword(password);
        return userDTO;
    }

    private LoginDto createLoginDTO(String email, String password) {
        LoginDto loginDTO = new LoginDto();
        loginDTO.setEmail(email);
        loginDTO.setPassword(password);
        return loginDTO;
    }

    @Test
    @DisplayName("Powinien zarejestrować nowego użytkownika z poprawnymi danymi")
    void shouldRegisterNewUser() throws Exception {
        String email = generateUniqueEmail();

        UserDTO userDTO = createUserDTO(TEST_USERNAME, email, TEST_PASSWORD);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.username").value(TEST_USERNAME))
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    @DisplayName("Powinien zalogować użytkownika i zwrócić token JWT")
    void shouldLoginAndReturnJwtToken() throws Exception {
        String email = generateUniqueEmail();

        UserDTO userDTO = createUserDTO(TEST_USERNAME, email, TEST_PASSWORD);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isOk());

        LoginDto loginDTO = createLoginDTO(email, TEST_PASSWORD);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.token").value(
                        matchesPattern("^[A-Za-z0-9-_=]+\\.[A-Za-z0-9-_=]+\\.[A-Za-z0-9-_.+/=]*$")
                ));
    }

    @Test
    @DisplayName("Powinien zwrócić 401 przy logowaniu z nieprawidłowym hasłem")
    void shouldReturn401WhenLoginWithWrongPassword() throws Exception {
        String email = generateUniqueEmail();

        UserDTO userDTO = createUserDTO(TEST_USERNAME, email, TEST_PASSWORD);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isOk());

        LoginDto loginDTO = createLoginDTO(email, "WrongPassword");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Powinien zwrócić 401 przy logowaniu nieistniejącego użytkownika")
    void shouldReturn401WhenLoginNonExistentUser() throws Exception {
        LoginDto loginDTO = createLoginDTO("nonexistent@example.com", "AnyPassword123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Powinien zwrócić 400 przy rejestracji z nieprawidłowym emailem")
    void shouldReturn400WhenRegisterWithInvalidEmail() throws Exception {
        UserDTO userDTO = createUserDTO("testuser", "invalid-email", "Password123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Powinien zwrócić 400 przy rejestracji z pustymi polami")
    void shouldReturn400WhenRegisterWithEmptyFields() throws Exception {
        UserDTO userDTO = createUserDTO("", "test@example.com", "");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Powinien zwrócić 400 przy logowaniu z pustym emailem")
    void shouldReturn400WhenLoginWithEmptyEmail() throws Exception {
        LoginDto loginDTO = createLoginDTO("", "Password123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Hasło powinno być zahashowane w bazie danych")
    void passwordShouldBeHashedInDatabase() throws Exception {
        String email = generateUniqueEmail();

        UserDTO userDTO = createUserDTO(TEST_USERNAME + "_hash", email, TEST_PASSWORD);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isOk());

        User savedUser = userRepository.findByEmail(email).orElseThrow();

        assertThat(savedUser.getPassword()).isNotEqualTo(TEST_PASSWORD);
        assertThat(savedUser.getPassword()).startsWith("$2");
    }

    @Test
    @DisplayName("Token JWT powinien mieć prawidłową strukturę")
    void jwtTokenShouldHaveValidStructure() throws Exception {
        String email = generateUniqueEmail();

        UserDTO userDTO = createUserDTO(TEST_USERNAME + "_jwt", email, TEST_PASSWORD);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isOk());

        LoginDto loginDTO = createLoginDTO(email, TEST_PASSWORD);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isOk())
                .andReturn();

        String jsonResponse = result.getResponse().getContentAsString();
        JsonNode jsonNode = objectMapper.readTree(jsonResponse);
        String token = jsonNode.get("token").asText();

        String[] parts = token.split("\\.");

        assertThat(parts).hasSize(3);
    }

    @Test
    @DisplayName("Powinien zwrócić 409 przy próbie rejestracji użytkownika z istniejącym emailem")
    void shouldReturn409WhenRegisterWithDuplicateEmail() throws Exception {
        String duplicateEmail = generateUniqueEmail();

        UserDTO firstUser = createUserDTO("first_user", duplicateEmail, "FirstPassword123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(firstUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(duplicateEmail));

        UserDTO secondUser = createUserDTO("second_user", duplicateEmail, "SecondPassword456");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(secondUser)))
                .andExpect(status().isConflict());
    }
}