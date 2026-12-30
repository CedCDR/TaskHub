package org.taskhub.tasks;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.taskhub.config.SecurityConfig;
import org.taskhub.tasks.dto.TaskCreateDto;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Aufgabe A16
 *
 * Neue Tests für deinen bestehenden TaskControllerTest. Übernimm die @Nested-Klasse.
 * Deine alten createTask-Tests mocken danach createTask(any(TaskCreateDto.class), any()).
 */
@WebMvcTest(TaskController.class)
@Import(SecurityConfig.class)
class TaskControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private TaskService taskService;

    @Nested
    @WithMockUser(username = "alice@taskhub.local", roles = "EMPLOYEE")
    class A16_TaskAnlegenMitBerechtigung {

        @Test
        void createTask_PassesEmailOfLoggedInUserToService() throws Exception {
            Task saved = new Task();
            saved.setId(10L);
            saved.setName("Login bauen");
            when(taskService.createTask(any(TaskCreateDto.class), eq("alice@taskhub.local"))).thenReturn(saved);

            mockMvc.perform(post("/api/v1/tasks")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Login bauen","projectId":3}
                                    """))
                    .andExpect(status().isCreated());

            verify(taskService).createTask(any(TaskCreateDto.class), eq("alice@taskhub.local"));
        }

        @Test
        void createTask_NotMemberOfProject_Returns403() throws Exception {
            when(taskService.createTask(any(TaskCreateDto.class), eq("alice@taskhub.local")))
                    .thenThrow(new AccessDeniedException("Nur Mitglieder dürfen Tasks in diesem Projekt anlegen."));

            mockMvc.perform(post("/api/v1/tasks")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Login bauen","projectId":3}
                                    """))
                    .andExpect(status().isForbidden());
        }
    }
}
