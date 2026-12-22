package org.taskhub.tasks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskhub.projects.ProjectRepository;
import org.taskhub.tasks.dto.TaskCreateDto;
import org.taskhub.users.UserRepository;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Aufgabe A04
 *
 * TaskService.createTask(TaskCreateDto dto) baut aus dem DTO eine neue Task-Entität
 * und speichert sie.
 */
@ExtendWith(MockitoExtension.class)
class TaskServiceCreateTest {

    @Mock private TaskRepository taskRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProjectRepository projectRepository;

    @InjectMocks private TaskService taskService;

    @Test
    void createTask_MapsAllFieldsFromDto() {
        Date due = new Date(1_800_000_000_000L);
        TaskCreateDto dto = new TaskCreateDto("Aufgabe1", "Beschreibung", due);
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        taskService.createTask(dto);

        // Wir "fangen" das Objekt ab, das an save() übergeben wurde
        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository, times(1)).save(captor.capture());
        Task saved = captor.getValue();

        assertEquals("Aufgabe1", saved.getName());
        assertEquals("Beschreibung", saved.getDescription());
        assertEquals(due, saved.getDueDate());
    }

    @Test
    void createTask_NewTaskIsUnassigned_WithoutUserAndProject() {
        TaskCreateDto dto = new TaskCreateDto("Aufgabe1", null, null);
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task result = taskService.createTask(dto);

        assertEquals(TaskProgress.UNASSIGNED, result.getProgress());
        assertNull(result.getResponsibleUser());
        assertNull(result.getProject());
    }

    @Test
    void createTask_ReturnsTheSavedEntity() {
        // Das Repository vergibt die ID -> der Service muss das Ergebnis von save() zurückgeben
        Task savedByDb = new Task();
        savedByDb.setId(42L);
        savedByDb.setName("Aufgabe1");
        when(taskRepository.save(any(Task.class))).thenReturn(savedByDb);

        Task result = taskService.createTask(new TaskCreateDto("Aufgabe1", null, null));

        assertEquals(42L, result.getId());
    }
}
