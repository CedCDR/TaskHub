package org.taskhub.tasks;

import java.util.List;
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
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.Project;
import org.taskhub.tasks.dto.TaskCreateDto;
import org.taskhub.users.User;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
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
@WithMockUser(roles = "ADMIN")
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

    /**
     * Aufgabe A06
     *
     * Endpunkte zum Ändern von Fortschritt, Verantwortlichem und Projekt einer Task.
     */
    @Nested
    class Zuweisungen {

        private Task task(Long id) {
            Task t = new Task();
            t.setId(id);
            t.setName("Aufgabe" + id);
            return t;
        }

        // ============ PATCH /api/v1/tasks/{id}/progress ============

        @Test
        void updateProgress_Returns200WithNewProgress() throws Exception {
            Task t = task(1L);
            t.setProgress(TaskProgress.IN_PROGRESS);
            when(taskService.updateTaskProgress(1L, TaskProgress.IN_PROGRESS)).thenReturn(t);

            mockMvc.perform(patch("/api/v1/tasks/1/progress")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"progress":"IN_PROGRESS"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.progress").value("IN_PROGRESS"));
        }

        @Test
        void updateProgress_Returns400_WhenProgressMissing() throws Exception {
            mockMvc.perform(patch("/api/v1/tasks/1/progress")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());

            verify(taskService, never()).updateTaskProgress(any(), any());
        }

        @Test
        void updateProgress_Returns404_WhenTaskMissing() throws Exception {
            when(taskService.updateTaskProgress(99L, TaskProgress.DONE))
                    .thenThrow(new ResourceNotFoundException("Task nicht gefunden mit ID: 99"));

            mockMvc.perform(patch("/api/v1/tasks/99/progress")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"progress":"DONE"}
                                    """))
                    .andExpect(status().isNotFound());
        }

        // ============ PUT/DELETE /api/v1/tasks/{taskId}/assignee ============

        @Test
        void assignUser_Returns200WithResponsibleUser() throws Exception {
            User user = new User();
            user.setId(3L);
            user.setFirstName("Alice");
            Task t = task(1L);
            t.setResponsibleUser(user);
            t.setProgress(TaskProgress.ASSIGNED);
            when(taskService.assignUserToTask(1L, 3L)).thenReturn(t);

            mockMvc.perform(put("/api/v1/tasks/1/assignee/3"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.responsibleUser.id").value(3))
                    .andExpect(jsonPath("$.progress").value("ASSIGNED"));
        }

        @Test
        void assignUser_Returns404_WhenUserMissing() throws Exception {
            when(taskService.assignUserToTask(1L, 99L))
                    .thenThrow(new ResourceNotFoundException("User nicht gefunden mit der ID: 99"));

            mockMvc.perform(put("/api/v1/tasks/1/assignee/99"))
                    .andExpect(status().isNotFound())
                    .andExpect(content().string("User nicht gefunden mit der ID: 99"));
        }

        @Test
        void removeUser_Returns200WithoutResponsibleUser() throws Exception {
            when(taskService.removeUserFromTask(1L)).thenReturn(task(1L));

            mockMvc.perform(delete("/api/v1/tasks/1/assignee"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.responsibleUser").value(nullValue()));
        }

        // ============ PUT/DELETE /api/v1/tasks/{taskId}/project ============

        @Test
        void addToProject_Returns200WithProjectId() throws Exception {
            Project project = new Project();
            project.setId(7L);
            Task t = task(1L);
            t.setProject(project);
            when(taskService.addTaskToProject(1L, 7L)).thenReturn(t);

            mockMvc.perform(put("/api/v1/tasks/1/project/7"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.projectId").value(7));
        }

        @Test
        void addToProject_Returns404_WhenProjectMissing() throws Exception {
            when(taskService.addTaskToProject(1L, 99L))
                    .thenThrow(new ResourceNotFoundException("Projekt nicht gefunden mit der ID: 99"));

            mockMvc.perform(put("/api/v1/tasks/1/project/99"))
                    .andExpect(status().isNotFound());
        }

        @Test
        void removeFromProject_Returns200WithoutProjectId() throws Exception {
            when(taskService.removeTaskFromProject(1L)).thenReturn(task(1L));

            mockMvc.perform(delete("/api/v1/tasks/1/project"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.projectId").value(nullValue()));
        }
    }

    /**
     * Aufgabe A10
     *
     * GET /api/v1/tasks?projectId=1 filtert nach Projekt, ohne Parameter kommen alle Tasks.
     */
    @Nested
    class FilterNachProjekt {

        private Task task(String name) {
            Task t = new Task();
            t.setName(name);
            return t;
        }

        @Test
        void getTasks_WithProjectId_UsesProjectFilter() throws Exception {
            when(taskService.getTasksByProjectId(1L)).thenReturn(List.of(task("A")));

            mockMvc.perform(get("/api/v1/tasks").param("projectId", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].name").value("A"));

            verify(taskService, never()).getAllTasks();
        }

        @Test
        void getTasks_WithoutProjectId_ReturnsAll() throws Exception {
            when(taskService.getAllTasks()).thenReturn(List.of(task("A"), task("B")));

            mockMvc.perform(get("/api/v1/tasks"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)));

            verify(taskService, never()).getTasksByProjectId(anyLong());
        }

        @Test
        void getTasks_WithUnknownProject_Returns404() throws Exception {
            when(taskService.getTasksByProjectId(99L))
                    .thenThrow(new ResourceNotFoundException("Projekt nicht gefunden mit der ID: 99"));

            mockMvc.perform(get("/api/v1/tasks").param("projectId", "99"))
                    .andExpect(status().isNotFound());
        }
    }
}
