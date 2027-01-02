package org.taskhub.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.taskhub.config.SecurityConfig;
import org.taskhub.users.UserController;
import org.taskhub.users.UserService;
import org.taskhub.users.dto.UserCreateDto;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Aufgabe A03
 *
 * Prüft, dass der GlobalExceptionHandler je nach Exception-Typ den richtigen HTTP-Status liefert.
 * Als "Transportmittel" dient der UserController, dessen Service hier gemockt wird.
 */
@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void resourceNotFoundException_Returns404WithMessage() throws Exception {
        when(userService.getUserById(99L))
                .thenThrow(new ResourceNotFoundException("User nicht gefunden mit der ID: 99"));

        mockMvc.perform(get("/api/v1/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("User nicht gefunden mit der ID: 99"));
    }

    @Test
    void conflictException_Returns409WithMessage() throws Exception {
        when(userService.createUser(any(UserCreateDto.class)))
                .thenThrow(new ConflictException("E-Mail ist bereits vergeben!"));

        String body = """
                {"firstName":"Cedric","lastName":"Abissa","email":"test@example.com","password":"Test1234"}
                """;

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(content().string("E-Mail ist bereits vergeben!"));
    }

    @Test
    void unexpectedRuntimeException_Returns500() throws Exception {
        // Ein unerwarteter Fehler ist KEIN "nicht gefunden" -> darf nicht 404 liefern
        when(userService.getUserById(1L)).thenThrow(new IllegalStateException("Datenbank kaputt"));

        mockMvc.perform(get("/api/v1/users/1"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void unexpectedRuntimeException_DoesNotLeakInternalMessage() throws Exception {
        // Interne Fehlermeldungen sollen nicht an den Client gehen
        when(userService.getUserById(1L)).thenThrow(new IllegalStateException("Datenbank kaputt"));

        mockMvc.perform(get("/api/v1/users/1"))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Datenbank kaputt"))));
    }
}
