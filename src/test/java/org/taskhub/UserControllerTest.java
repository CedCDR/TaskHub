package org.taskhub;


import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.taskhub.config.SecurityConfig;
import org.taskhub.exception.ConflictException;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.roles.Role;
import org.taskhub.users.User;
import org.taskhub.users.UserController;
import org.taskhub.users.UserService;
import org.taskhub.users.dto.UserCreateDto;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
public class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;


    // ==================================
    // Tests für getUserById()
    // ==================================

    @Test
    void getUserById_ReturnsUserDetailDto_WhenUserExists() throws Exception
    {
        User dummyUser = new User();
        dummyUser.setId(1L);
        dummyUser.setFirstName("Cedric");
        dummyUser.setEmail("c.abissa@gmail.com");

        when(userService.getUserById(1L)).thenReturn(dummyUser);

        mockMvc.perform(get("/api/v1/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").value("Cedric"))
                .andExpect(jsonPath("$.email").value("c.abissa@gmail.com"));
    }

    @Test
    void getUserById_Returns404_WhenUserDoesntExist() throws Exception
    {
        when(userService.getUserById(99L)).thenThrow(new ResourceNotFoundException("User nicht gefunden mit der ID: 99"));

        mockMvc.perform(get("/api/v1/users/99"))
                .andExpect(status().isNotFound()) // Wir erwarten den 404 Status!
                .andExpect(content().string("User nicht gefunden mit der ID: 99"));
    }

    // =============================
    // Tests für getAllUsers()
    // =============================

    @Test
    void getAllUsers_ReturnsListOfUserSummaryDtos_WhenUsersExist() throws Exception {

        User user1 = new User();
        user1.setId(1L);
        user1.setFirstName("Spongebob");

        User user2 = new User();
        user2.setId(2L);
        user2.setFirstName("Patrick");

        when(userService.getAllUsers()).thenReturn(List.of(user1, user2));

        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isOk())
                // Prüft, ob das JSON-Array genau 2 Elemente hat
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].firstName").value("Spongebob"))
                .andExpect(jsonPath("$[1].firstName").value("Patrick"));
    }

    @Test
    void getAllUsers_ReturnsEmptyList_WhenDatabaseIsEmpty() throws Exception {

        when(userService.getAllUsers()).thenReturn(List.of()); // Leere Liste vom Service

        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isOk()) // Es muss trotzdem ein 200 OK sein!
                .andExpect(jsonPath("$", hasSize(0))); // Das JSON-Array muss leer sein
    }

    // ==========================
    // Tests für createUser()
    // ==========================

    @Test
    void createUser_Returns201AndUserDetailDto_WhenDataIsValid() throws Exception
    {
        UserCreateDto requestDto  = new UserCreateDto(
                "Cedric", "Abissa",
                "c.abissa@gmail.com", "Test1234");

        User savedUser = new User();
        savedUser.setId(67L);
        savedUser.setFirstName("Cedric");
        savedUser.setLastName("Abissa");
        savedUser.setEmail("c.abissa@gmail.com");
        savedUser.setRoles(Set.of());

        when(userService.createUser(any(UserCreateDto.class))).thenReturn(savedUser);

        mockMvc.perform(post("/api/v1/users")
                // Das Request ist in JSON-Format
                .contentType(MediaType.APPLICATION_JSON)
                // Objekt in JSON wandeln
                .content(objectMapper.writeValueAsString(requestDto)))
                // Erwarte 201 Created
                .andExpect(status().isCreated())
                // Prüfe den Location Header
                .andExpect(header().string("Location", "/api/v1/users/67"))
                // Prüfe die generierte ID im Body
                .andExpect(jsonPath("$.id").value(67))
                .andExpect(jsonPath("$.firstName").value("Cedric"));

    }

    @Test
    void createUser_Returns400BadRequest_WhenDataIsInvalid() throws Exception
    {
        UserCreateDto invalidDto = new UserCreateDto("Cedric", "Abissa",
                "keine-mail","abc");

        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createUser_Returns409Conflict_WhenEmailAlreadyExists() throws Exception
    {
        String exceptionMessage = "Diese E-Mail ist bereits registriert.";

        when(userService.createUser(any(UserCreateDto.class))).thenThrow(new ConflictException(exceptionMessage));

        UserCreateDto requestDto  = new UserCreateDto(
                "Cedric", "Abissa",
                "c.abissa@gmail.com", "Test1234");

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                // Erwarte 409 Conflict
                .andExpect(status().isConflict())
                // Erwarte Fehlermeldung "Diese E-Mail ist bereits registriert."
                .andExpect(content().string(exceptionMessage));
    }

    // =============================
    // Tests für deleteUser()
    // =============================

    @Test
    void deleteUser_Returns204NoContent_WhenUserExists() throws Exception
    {
        Mockito.doNothing().when(userService).deleteUser(1L);

        mockMvc.perform(delete("/api/v1/users/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteUser_Returns404NotFound_WhenUserDoesNotExist() throws Exception
    {
        doThrow(new ResourceNotFoundException("User nicht gefunden mit ID: 99"))
                .when(userService).deleteUser(99L);


        mockMvc.perform(delete("/api/v1/users/99"))
                .andExpect(status().isNotFound()) // Erwarte 404 Not Found vom Handler
                .andExpect(content().string("User nicht gefunden mit ID: 99"));
    }

    // =============================
    // Tests für assignRoleToUser()
    // =============================

    @Test
    void assignRoleToUser_Returns200AndUpdatedUser_WhenSuccessful() throws Exception
    {

        Role adminRole = new Role();
        adminRole.setId(2L);
        adminRole.setName("ADMIN");

        User updatedUser = new User();
        updatedUser.setId(1L);
        updatedUser.setFirstName("Cedric");
        updatedUser.setRoles(Set.of(adminRole)); // Der User hat die Rolle jetzt!

        when(userService.assignRoleToUser(1L, 2L)).thenReturn(updatedUser);

        mockMvc.perform(put("/api/v1/users/1/roles/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                // Wir prüfen gezielt, ob das Array "roles" den Wert "ADMIN" enthält!
                .andExpect(jsonPath("$.roles", hasItem("ADMIN")));
    }

    @Test
    void assignRoleToUser_Returns404_WhenUserNotFound() throws Exception
    {

        when(userService.assignRoleToUser(99L, 2L))
                .thenThrow(new ResourceNotFoundException("User nicht gefunden mit der ID: 99"));

        mockMvc.perform(put("/api/v1/users/99/roles/2"))
                .andExpect(status().isNotFound()) // Unser GlobalExceptionHandler greift ein!
                .andExpect(content().string("User nicht gefunden mit der ID: 99"));
    }

    // =============================
    // Tests für RemoveRoleFromUser()
    // =============================

    @Test
    void removeRoleFromUser_Returns200AndUpdatedUser_WhenSuccessful() throws Exception {

        User updatedUser = new User();
        updatedUser.setId(1L);
        updatedUser.setFirstName("Cedric");
        // Wir setzen eine leere Liste, weil die Rolle ja entfernt wurde!
        updatedUser.setRoles(Set.of());

        when(userService.removeRoleFromUser(1L, 2L)).thenReturn(updatedUser);

        mockMvc.perform(delete("/api/v1/users/1/roles/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                // Wir prüfen gezielt, ob das Array "roles" jetzt leer ist (Größe 0)
                .andExpect(jsonPath("$.roles", hasSize(0)));
    }

    @Test
    void removeRoleFromUser_Returns404_WhenUserNotFound() throws Exception {

        when(userService.removeRoleFromUser(99L, 2L))
                .thenThrow(new ResourceNotFoundException("User nicht gefunden mit der ID: 99"));

        mockMvc.perform(delete("/api/v1/users/99/roles/2"))
                .andExpect(status().isNotFound()) // Unser GlobalExceptionHandler greift ein!
                .andExpect(content().string("User nicht gefunden mit der ID: 99"));
    }
}
