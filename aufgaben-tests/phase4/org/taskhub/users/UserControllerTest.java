package org.taskhub.users;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.taskhub.config.SecurityConfig;
import org.taskhub.users.dto.UserCreateDto;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Aufgaben A14 und A15
 *
 * Neue Tests für deinen bestehenden UserControllerTest. Übernimm die @Nested-Klassen.
 * Deine alten Tests brauchen danach @WithMockUser(roles = "ADMIN") an der Testklasse.
 */
@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    private static final String VALID_USER_JSON = """
            {"firstName":"Max","lastName":"Muster","email":"max@taskhub.local","password":"Test1234"}
            """;

    @Autowired private MockMvc mockMvc;

    @MockitoBean private UserService userService;

    private User user(Long id) {
        User u = new User();
        u.setId(id);
        u.setFirstName("Max");
        u.setLastName("Muster");
        u.setEmail("max@taskhub.local");
        return u;
    }

    @Nested
    class A14_OhneLogin {

        @Test
        void getAllUsers_WithoutLogin_Returns401() throws Exception {
            mockMvc.perform(get("/api/v1/users"))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(userService);
        }
    }

    @Nested
    @WithMockUser(roles = "EMPLOYEE")
    class A15_AlsMitarbeiter {

        @Test
        void getAllUsers_Returns200() throws Exception {
            when(userService.getAllUsers()).thenReturn(List.of(user(1L)));

            mockMvc.perform(get("/api/v1/users"))
                    .andExpect(status().isOk());
        }

        @Test
        void createUser_Returns403_AndServiceNotCalled() throws Exception {
            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_USER_JSON))
                    .andExpect(status().isForbidden());

            verify(userService, never()).createUser(any());
        }

        @Test
        void deleteUser_Returns403() throws Exception {
            mockMvc.perform(delete("/api/v1/users/1"))
                    .andExpect(status().isForbidden());

            verify(userService, never()).deleteUser(anyLong());
        }

        @Test
        void assignRoleToUser_Returns403() throws Exception {
            mockMvc.perform(put("/api/v1/users/1/roles/2"))
                    .andExpect(status().isForbidden());

            verify(userService, never()).assignRoleToUser(anyLong(), anyLong());
        }

        @Test
        void removeRoleFromUser_Returns403() throws Exception {
            mockMvc.perform(delete("/api/v1/users/1/roles/2"))
                    .andExpect(status().isForbidden());

            verify(userService, never()).removeRoleFromUser(anyLong(), anyLong());
        }
    }

    @Nested
    @WithMockUser(roles = "ADMIN")
    class A15_AlsAdmin {

        @Test
        void createUser_Returns201() throws Exception {
            when(userService.createUser(any(UserCreateDto.class))).thenReturn(user(7L));

            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_USER_JSON))
                    .andExpect(status().isCreated());
        }

        @Test
        void deleteUser_Returns204() throws Exception {
            mockMvc.perform(delete("/api/v1/users/7"))
                    .andExpect(status().isNoContent());

            verify(userService).deleteUser(7L);
        }
    }
}
