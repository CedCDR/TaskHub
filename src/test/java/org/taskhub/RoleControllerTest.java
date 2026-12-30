package org.taskhub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.taskhub.config.SecurityConfig;
import org.taskhub.exception.ConflictException;
import org.taskhub.roles.Role;
import org.taskhub.roles.RoleController;
import org.taskhub.roles.RoleService;
import org.taskhub.roles.dto.RoleCreateDto;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Aufgabe A11
 *
 * RoleController unter /api/v1/roles.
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

    @Test
    void getAllRoles_Returns200AndRoleDtos() throws Exception {
        when(roleService.getAllRoles()).thenReturn(List.of(role(1L, "ADMIN"), role(2L, "MITARBEITER")));

        mockMvc.perform(get("/api/v1/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("ADMIN"))
                .andExpect(jsonPath("$[1].name").value("MITARBEITER"));
    }

    @Test
    void createRole_Returns201WithLocation() throws Exception {
        when(roleService.createRole(any(RoleCreateDto.class))).thenReturn(role(3L, "GAST"));

        mockMvc.perform(post("/api/v1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"gast"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/roles/3"))
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.name").value("GAST"));
    }

    @Test
    void createRole_Returns400_WhenNameBlank() throws Exception {
        mockMvc.perform(post("/api/v1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" "}
                                """))
                .andExpect(status().isBadRequest());

        verify(roleService, never()).createRole(any());
    }

    @Test
    void createRole_Returns409_WhenRoleExists() throws Exception {
        when(roleService.createRole(any(RoleCreateDto.class)))
                .thenThrow(new ConflictException("Rolle existiert bereits: ADMIN"));

        mockMvc.perform(post("/api/v1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"admin"}
                                """))
                .andExpect(status().isConflict());
    }
}
