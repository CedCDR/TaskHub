package tasks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.Project;
import org.taskhub.projects.ProjectRepository;
import org.taskhub.tasks.Task;
import org.taskhub.tasks.TaskProgress;
import org.taskhub.tasks.TaskRepository;
import org.taskhub.tasks.TaskService;
import org.taskhub.tasks.dto.TaskCreateDto;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;

import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Aufgabe A04
 *
 * TaskService.createTask(TaskCreateDto dto) baut aus dem DTO eine neue Task-Entität
 * und speichert sie.
 *
 * TaskCreateDto(name, description, dueDate, projectId, responsibleUserId)
 * projectId und responsibleUserId sind optional (dürfen null sein).
 */
@ExtendWith(MockitoExtension.class)
class TaskServiceCreateTest {

    @Mock private TaskRepository taskRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProjectRepository projectRepository;

    @InjectMocks private TaskService taskService;

    // ---------- Ohne Projekt und Nutzer ----------

    @Test
    void createTask_MapsAllFieldsFromDto() {
        Date due = new Date(1_800_000_000_000L);
        TaskCreateDto dto = new TaskCreateDto("Aufgabe1", "Beschreibung", due, null, null);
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
        TaskCreateDto dto = new TaskCreateDto("Aufgabe1", null, null, null, null);
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task result = taskService.createTask(dto);

        assertEquals(TaskProgress.UNASSIGNED, result.getProgress());
        assertNull(result.getResponsibleUser());
        assertNull(result.getProject());
        // Ohne IDs gibt es nichts nachzuschlagen
        verifyNoInteractions(userRepository, projectRepository);
    }

    @Test
    void createTask_ReturnsTheSavedEntity() {
        // Das Repository vergibt die ID -> der Service muss das Ergebnis von save() zurückgeben
        Task savedByDb = new Task();
        savedByDb.setId(42L);
        savedByDb.setName("Aufgabe1");
        when(taskRepository.save(any(Task.class))).thenReturn(savedByDb);

        Task result = taskService.createTask(new TaskCreateDto("Aufgabe1", null, null, null, null));

        assertEquals(42L, result.getId());
    }

    // ---------- Mit Projekt ----------

    @Test
    void createTask_WithProjectId_SetsProject() {
        Project project = new Project();
        project.setId(3L);
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task result = taskService.createTask(new TaskCreateDto("Aufgabe1", null, null, 3L, null));

        assertSame(project, result.getProject());
        // Ein Projekt allein macht den Task nicht "zugewiesen"
        assertEquals(TaskProgress.UNASSIGNED, result.getProgress());
        assertNull(result.getResponsibleUser());
    }

    @Test
    void createTask_UnknownProjectId_ThrowsNotFound_AndSavesNothing() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> taskService.createTask(new TaskCreateDto("Aufgabe1", null, null, 99L, null)));

        verify(taskRepository, never()).save(any());
    }

    // ---------- Mit verantwortlichem Nutzer ----------

    @Test
    void createTask_WithResponsibleUserId_SetsUserAndStatusAssigned() {
        User user = new User();
        user.setId(5L);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task result = taskService.createTask(new TaskCreateDto("Aufgabe1", null, null, null, 5L));

        assertSame(user, result.getResponsibleUser());
        assertEquals(TaskProgress.ASSIGNED, result.getProgress());
        assertNull(result.getProject());
    }

    @Test
    void createTask_UnknownResponsibleUserId_ThrowsNotFound_AndSavesNothing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> taskService.createTask(new TaskCreateDto("Aufgabe1", null, null, null, 99L)));

        verify(taskRepository, never()).save(any());
    }

    // ---------- Beides ----------

    @Test
    void createTask_WithProjectAndUser_SetsBoth() {
        Project project = new Project();
        project.setId(3L);
        User user = new User();
        user.setId(5L);
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task result = taskService.createTask(new TaskCreateDto("Aufgabe1", "Beschreibung", null, 3L, 5L));

        assertSame(project, result.getProject());
        assertSame(user, result.getResponsibleUser());
        assertEquals(TaskProgress.ASSIGNED, result.getProgress());
        verify(taskRepository, times(1)).save(any(Task.class));
    }
}
