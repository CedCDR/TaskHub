package org.taskhub.roles;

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
import org.taskhub.roles.dto.RoleCreateDto;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Aufgabe A15
 *
 * Neue Tests für deinen bestehenden RoleControllerTest. Übernimm die @Nested-Klasse.
 */
@WebMvcTest(RoleController.class)
@Import(SecurityConfig.class)
class RoleControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private RoleService roleService;

    private Role role(Long id, String name) {
        Role r = new Role();
        r.setId(id);
        r.setName(name);
        return r;
    }

    @Nested
    class A15_Berechtigungen {

        @Test
        @WithMockUser(roles = "EMPLOYEE")
        void getAllRoles_AsEmployee_Returns200() throws Exception {
            when(roleService.getAllRoles()).thenReturn(List.of(role(1L, "ADMIN")));

            mockMvc.perform(get("/api/v1/roles"))
                    .andExpect(status().isOk());
        }

        @Test
        @WithMockUser(roles = "EMPLOYEE")
        void createRole_AsEmployee_Returns403_AndServiceNotCalled() throws Exception {
            mockMvc.perform(post("/api/v1/roles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"TESTER"}
                                    """))
                    .andExpect(status().isForbidden());

            verify(roleService, never()).createRole(any());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        void createRole_AsAdmin_Returns201() throws Exception {
            when(roleService.createRole(any(RoleCreateDto.class))).thenReturn(role(9L, "TESTER"));

            mockMvc.perform(post("/api/v1/roles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"TESTER"}
                                    """))
                    .andExpect(status().isCreated());
        }
    }
}
