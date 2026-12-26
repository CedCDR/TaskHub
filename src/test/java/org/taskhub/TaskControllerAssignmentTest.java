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
import org.taskhub.tasks.TaskProgress;
import org.taskhub.tasks.TaskService;
import org.taskhub.users.User;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Aufgabe A06
 *
 * Endpunkte zum Ändern von Fortschritt, Verantwortlichem und Projekt einer Task.
 */
@WebMvcTest(TaskController.class)
@Import(SecurityConfig.class)
class TaskControllerAssignmentTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private TaskService taskService;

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
