package org.taskhub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.taskhub.config.SecurityConfig;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.Project;
import org.taskhub.tasks.Task;
import org.taskhub.tasks.TaskController;
import org.taskhub.tasks.TaskService;
import org.taskhub.tasks.dto.TaskCreateDto;
import org.taskhub.users.User;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Aufgabe A05
 *
 * GET-Tests (sollten mit deinem bestehenden Code schon grün sein),
 * dazu POST /api/v1/tasks und DELETE /api/v1/tasks/{id}.
 */
@WebMvcTest(TaskController.class)
@Import(SecurityConfig.class)
class TaskControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private TaskService taskService;

    private Task task(Long id, String name) {
        Task t = new Task();
        t.setId(id);
        t.setName(name);
        return t;
    }

    // ============ GET /api/v1/tasks/{id} ============

    @Test
    void getTaskById_Returns200AndDetailDto() throws Exception {
        User user = new User();
        user.setId(5L);
        user.setFirstName("Cedric");
        Project project = new Project();
        project.setId(7L);

        Task t = task(1L, "Aufgabe1");
        t.setDescription("Beschreibung");
        t.setResponsibleUser(user);
        t.setProject(project);
        when(taskService.getTaskById(1L)).thenReturn(t);

        mockMvc.perform(get("/api/v1/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Aufgabe1"))
                .andExpect(jsonPath("$.description").value("Beschreibung"))
                .andExpect(jsonPath("$.progress").value("UNASSIGNED"))
                .andExpect(jsonPath("$.responsibleUser.id").value(5))
                .andExpect(jsonPath("$.responsibleUser.firstName").value("Cedric"))
                .andExpect(jsonPath("$.projectId").value(7));
    }

    @Test
    void getTaskById_Returns404_WhenMissing() throws Exception {
        when(taskService.getTaskById(99L))
                .thenThrow(new ResourceNotFoundException("Task nicht gefunden mit der ID: 99"));

        mockMvc.perform(get("/api/v1/tasks/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Task nicht gefunden mit der ID: 99"));
    }

    // ============ GET /api/v1/tasks ============

    @Test
    void getAllTasks_Returns200AndList() throws Exception {
        when(taskService.getAllTasks()).thenReturn(List.of(task(1L, "A"), task(2L, "B")));

        mockMvc.perform(get("/api/v1/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("A"))
                .andExpect(jsonPath("$[1].name").value("B"));
    }

    @Test
    void getAllTasks_ReturnsEmptyList() throws Exception {
        when(taskService.getAllTasks()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // ============ POST /api/v1/tasks ============

    @Test
    void createTask_Returns201WithLocationAndBody() throws Exception {
        Task saved = task(10L, "Neue Aufgabe");
        saved.setDescription("Beschreibung");
        when(taskService.createTask(any(TaskCreateDto.class))).thenReturn(saved);

        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Neue Aufgabe","description":"Beschreibung"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/tasks/10"))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Neue Aufgabe"))
                .andExpect(jsonPath("$.progress").value("UNASSIGNED"));
    }

    @Test
    void createTask_Returns400_WhenNameIsBlank() throws Exception {
        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"   ","description":"Beschreibung"}
                                """))
                .andExpect(status().isBadRequest());

        // Bei ungültigen Daten darf der Service gar nicht erst aufgerufen werden
        verify(taskService, never()).createTask(any());
    }

    @Test
    void createTask_Returns400_WhenNameIsMissing() throws Exception {
        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ============ DELETE /api/v1/tasks/{id} ============

    @Test
    void deleteTask_Returns204() throws Exception {
        doNothing().when(taskService).deleteTask(1L);

        mockMvc.perform(delete("/api/v1/tasks/1"))
                .andExpect(status().isNoContent());

        verify(taskService).deleteTask(1L);
    }

    @Test
    void deleteTask_Returns404_WhenMissing() throws Exception {
        doThrow(new ResourceNotFoundException("Task nicht gefunden mit ID: 99"))
                .when(taskService).deleteTask(99L);

        mockMvc.perform(delete("/api/v1/tasks/99"))
                .andExpect(status().isNotFound());
    }
}
