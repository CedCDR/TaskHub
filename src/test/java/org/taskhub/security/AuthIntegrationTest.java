package org.taskhub.security;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.taskhub.roles.Role;
import org.taskhub.roles.RoleRepository;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Aufgaben A13 und A14
 *
 * Startet die ganze Anwendung mit H2 und prüft Start-Daten, Login und den Schutz der Endpunkte
 * von außen, so wie ein Client sie benutzt. Die Admin-Zugangsdaten werden hier per Property gesetzt.
 */
@SpringBootTest(properties = {
        "taskhub.admin.email=test-admin@taskhub.local",
        "taskhub.admin.password=Geheim123!",
        "taskhub.jwt.expiration-minutes=60"
})
@AutoConfigureMockMvc
class AuthIntegrationTest {

    private static final String ADMIN_EMAIL = "test-admin@taskhub.local";
    private static final String ADMIN_PASSWORD = "Geheim123!";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtDecoder jwtDecoder;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password)));
    }

    private String adminToken() throws Exception {
        String body = login(ADMIN_EMAIL, ADMIN_PASSWORD).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    @Nested
    class A13_StartDaten {

        @Test
        void startup_CreatesDefaultRoles() {
            assertTrue(roleRepository.existsByName("ADMIN"));
            assertTrue(roleRepository.existsByName("PROJECT_LEAD"));
            assertTrue(roleRepository.existsByName("EMPLOYEE"));
        }

        @Test
        @Transactional // hält die DB-Session offen, damit admin.getRoles() nachgeladen werden kann
        void startup_CreatesAdminWithAdminRoleAndHashedPassword() {
            User admin = userRepository.findByEmail(ADMIN_EMAIL).orElseThrow();

            List<String> roleNames = admin.getRoles().stream().map(Role::getName).toList();
            assertTrue(roleNames.contains("ADMIN"));
            // Nie Klartext speichern: BCrypt-Hashes beginnen mit "$2"
            assertNotEquals(ADMIN_PASSWORD, admin.getPassword());
            assertTrue(admin.getPassword().startsWith("$2"));
        }
    }

    @Nested
    class A14_Login {

        @Test
        void login_WithCorrectCredentials_Returns200AndBearerToken() throws Exception {
            login(ADMIN_EMAIL, ADMIN_PASSWORD)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").isNotEmpty())
                    .andExpect(jsonPath("$.tokenType").value("Bearer"))
                    .andExpect(jsonPath("$.expiresIn").value(3600));
        }

        @Test
        void login_TokenContainsEmailRolesAndExpiry() throws Exception {
            Jwt jwt = jwtDecoder.decode(adminToken());

            assertEquals(ADMIN_EMAIL, jwt.getSubject());
            List<String> roles = jwt.getClaimAsStringList("roles");
            assertTrue(roles.contains("ADMIN"), "Claim 'roles' muss ADMIN enthalten (ohne ROLE_-Präfix)");
            assertTrue(jwt.getExpiresAt().isAfter(Instant.now()));
        }

        @Test
        void login_WithWrongPassword_Returns401() throws Exception {
            login(ADMIN_EMAIL, "falsch").andExpect(status().isUnauthorized());
        }

        @Test
        void login_WithUnknownEmail_Returns401() throws Exception {
            login("niemand@taskhub.local", ADMIN_PASSWORD).andExpect(status().isUnauthorized());
        }

        @Test
        void login_WithoutEmail_Returns400() throws Exception {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"password":"egal"}
                                    """))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    class A14_GeschuetzteEndpunkte {

        @Test
        void request_WithoutToken_Returns401() throws Exception {
            mockMvc.perform(get("/api/v1/roles"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void request_WithValidToken_Returns200() throws Exception {
            mockMvc.perform(get("/api/v1/roles")
                            .header("Authorization", "Bearer " + adminToken()))
                    .andExpect(status().isOk());
        }

        @Test
        void request_WithManipulatedToken_Returns401() throws Exception {
            // Signatur kaputt machen: der Server muss das Token ablehnen
            String broken = adminToken() + "abc";

            mockMvc.perform(get("/api/v1/roles")
                            .header("Authorization", "Bearer " + broken))
                    .andExpect(status().isUnauthorized());
        }
    }
}
