package org.taskhub;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.ProjectRepository;
import org.taskhub.tasks.Task;
import org.taskhub.tasks.TaskRepository;
import org.taskhub.tasks.TaskService;
import org.taskhub.users.UserRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Aufgabe A10
 *
 * TaskService.getTasksByProject(Long projectId)
 */
@ExtendWith(MockitoExtension.class)
class TasksByProjectTest {

    @Mock private TaskRepository taskRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProjectRepository projectRepository;

    @InjectMocks private TaskService taskService;

    @Test
    void getTasksByProject_ReturnsTasksFromRepository() {
        Task a = new Task();
        a.setName("A");
        when(projectRepository.existsById(1L)).thenReturn(true);
        when(taskRepository.findByProjectId(1L)).thenReturn(List.of(a));

        List<Task> result = taskService.getTasksByProjectId(1L);

        assertEquals(1, result.size());
        assertEquals("A", result.getFirst().getName());
    }

    @Test
    void getTasksByProject_ThrowsNotFound_WhenProjectMissing() {
        // Leere Liste wäre irreführend: Der Client soll erfahren, dass es das Projekt nicht gibt
        when(projectRepository.existsById(99L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> taskService.getTasksByProjectId(99L));
        verify(taskRepository, never()).findByProjectId(anyLong());
    }
}
