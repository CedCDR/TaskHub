package org.taskhub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.taskhub.config.SecurityConfig;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.tasks.Task;
import org.taskhub.tasks.TaskController;
import org.taskhub.tasks.TaskService;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Aufgabe A10
 *
 * GET /api/v1/tasks?projectId=1 filtert nach Projekt, ohne Parameter kommen alle Tasks.
 */
@WebMvcTest(TaskController.class)
@Import(SecurityConfig.class)
class TaskControllerFilterTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private TaskService taskService;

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
