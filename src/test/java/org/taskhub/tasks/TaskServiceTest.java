package org.taskhub.tasks;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.Project;
import org.taskhub.projects.ProjectRepository;
import org.taskhub.tasks.dto.TaskCreateDto;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectRepository projectRepository;

    @InjectMocks
    private TaskService taskService;

    // =============================
    // Tests für getTaskById()
    // =============================
    @Test
    void getTaskById_ReturnsTask_WhenTaskExists()
    {
        Task dummyTask = new Task();
        dummyTask.setId(1L);
        dummyTask.setName("Aufgabe1");

        when(taskRepository.findById(1L)).thenReturn(Optional.of(dummyTask));

        Task result = taskService.getTaskById(1L);

        assertNotNull(result);
        assertEquals("Aufgabe1", result.getName());
    }

    @Test
    void getTaskById_ThrowsException_WhenTaskDoesntExist()
    {
        when(taskRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            taskService.getTaskById(99L);
        });

        assertTrue(exception.getMessage().contains("Task nicht gefunden"));
    }

    // =============================
    // Tests für createTask()
    // =============================

    @Test
    void createTask_CreatesAndReturnsUnassignedTask()
    {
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

    // =============================
    // Tests für updateTaskProgress()
    // =============================

   @Test
    void updateTaskProgress_updatesProgress()
    {
        Task dummyTask = new Task();
        dummyTask.setId(1L);
        dummyTask.setName("Aufgabe1");
        dummyTask.setProgress(TaskProgress.UNASSIGNED);

        when(taskRepository.findById(1L)).thenReturn(Optional.of(dummyTask));
        when(taskRepository.save(dummyTask)).thenReturn(dummyTask);

        Task result = taskService.updateTaskProgress(1L, TaskProgress.IN_PROGRESS);

        assertEquals(TaskProgress.IN_PROGRESS, result.getProgress());
    }


    // =============================
    // Tests für deleteTask()
    // =============================

    @Test
    void deleteTask_DeletesTaskOnce_WhenTaskExists()
    {
        when(taskRepository.existsById(1L)).thenReturn(true);
        taskService.deleteTask(1L);

        verify(taskRepository, times(1)).deleteById(1L);
    }

    @Test
    void deleteTask_ThrowsException_WhenTaskDoesntExist()
    {
        when(taskRepository.existsById(99L)).thenReturn(false);
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            taskService.deleteTask(99L);
        });

        assertTrue(exception.getMessage().contains("Task nicht gefunden"));
        verify(taskRepository, times(0)).deleteById(99L);
    }

    // =============================
    // Tests für assignUserToTask()
    // =============================

    @Test
    void assignUserToTask_SetsResponsibleUser()
    {
        User dummyUser = new User();
        dummyUser.setId(1L);
        dummyUser.setFirstName("Cedric");

        Task dummyTask = new Task();
        dummyTask.setId(1L);
        dummyTask.setName("Aufgabe1");

        when(taskRepository.findById(1L)).thenReturn(Optional.of(dummyTask));
        when(taskRepository.save(dummyTask)).thenReturn(dummyTask);
        when(userRepository.findById(1L)).thenReturn(Optional.of(dummyUser));

        Task result = taskService.assignUserToTask(1L, 1L);

        assertEquals(result.getResponsibleUser(), dummyUser);
    }

    @Test
    void assignUserToTask_ThrowsException_WhenTaskDoesntExist()
    {
        User dummyUser = new User();
        dummyUser.setId(1L);
        dummyUser.setFirstName("Cedric");

        when(taskRepository.findById(99L)).thenReturn(Optional.empty());
        when(userRepository.findById(1L)).thenReturn(Optional.of(dummyUser));

        RuntimeException exception =  assertThrows(ResourceNotFoundException.class, () -> {
            taskService.assignUserToTask(99L, 1L);
        });

        assertTrue(exception.getMessage().contains("Task nicht gefunden"));
    }

    @Test
    void assignUserToTask_ThrowsException_WhenUserDoesntExist()
    {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException exception =  assertThrows(RuntimeException.class, () -> {
            taskService.assignUserToTask(1L, 99L);
        });
        assertTrue(exception.getMessage().contains("User nicht gefunden"));
    }

    @Test
    void assignUserToTask_SetsNewUser_IfResponsibleUserIsSet()
    {
        User responsibleUser = new User();
        responsibleUser.setId(1L);
        responsibleUser.setFirstName("Cedric");

        User dummyUser = new User();
        dummyUser.setId(2L);
        dummyUser.setFirstName("Alice");

        Task dummyTask = new Task();
        dummyTask.setId(1L);
        dummyTask.setName("Aufgabe1");
        dummyTask.setResponsibleUser(responsibleUser);

        when(taskRepository.findById(1L)).thenReturn(Optional.of(dummyTask));
        when(taskRepository.save(dummyTask)).thenReturn(dummyTask);
        when(userRepository.findById(2L)).thenReturn(Optional.of(dummyUser));


        Task result = taskService.assignUserToTask(1L, 2L);

        assertEquals(result.getResponsibleUser(), dummyUser);
        assertNotEquals(result.getResponsibleUser(), responsibleUser);
    }

    @Test
    void assignUserToTask_SetsProgressTo_ASSIGNED() {
        Task dummyTask = new Task();
        dummyTask.setId(1L);
        dummyTask.setName("Aufgabe1");

        assertEquals(TaskProgress.UNASSIGNED, dummyTask.getProgress());

        User dummyUser = new User();
        dummyUser.setId(1L);
        dummyUser.setFirstName("Cedric");

        when(taskRepository.findById(1L)).thenReturn(Optional.of(dummyTask));
        when(taskRepository.save(dummyTask)).thenReturn(dummyTask);
        when(userRepository.findById(1L)).thenReturn(Optional.of(dummyUser));


        Task result = taskService.assignUserToTask(1L, 1L);

        assertEquals(TaskProgress.ASSIGNED, result.getProgress());
    }

    // ==================================
    // Tests für removeUserFromTask()
    // ==================================

    @Test
    void removeUserFromTask_RemovesResponsibleUser()
    {
        User dummyUser = new User();
        dummyUser.setId(1L);
        dummyUser.setFirstName("Cedric");

        Task dummyTask = new Task();
        dummyTask.setId(1L);
        dummyTask.setName("Aufgabe1");
        dummyTask.setResponsibleUser(dummyUser);

        when(taskRepository.findById(1L)).thenReturn(Optional.of(dummyTask));
        when(taskRepository.save(dummyTask)).thenReturn(dummyTask);

        Task result = taskService.removeUserFromTask(1L);

        assertNull(result.getResponsibleUser());
    }
    // ==================================
    // Tests für addTaskToProject()
    // ==================================
    @Test
    void addTaskToProject_SetsProject()
    {
        Project dummyProject  = new Project();
        dummyProject.setId(1L);
        dummyProject.setName("TaskHub");

        Task dummyTask = new Task();
        dummyTask.setId(1L);
        dummyTask.setName("Aufgabe1");

        when(taskRepository.findById(1L)).thenReturn(Optional.of(dummyTask));
        when(taskRepository.save(dummyTask)).thenReturn(dummyTask);
        when(projectRepository.findById(1L)).thenReturn(Optional.of(dummyProject));

        Task result  = taskService.addTaskToProject(1L, 1L);

        assertEquals(dummyProject, result.getProject());
    }

    @Test
    void addTaskToProject_SetsProject_IfProjectIsSet()
    {
        Project dummyProject  = new Project();
        dummyProject.setId(1L);
        dummyProject.setName("TaskHub");

        Project existingProject = new Project();
        existingProject.setId(2L);
        existingProject.setName("Enterprise");

        Task dummyTask = new Task();
        dummyTask.setId(1L);
        dummyTask.setName("Aufgabe1");
        dummyTask.setProject(existingProject);

        when(taskRepository.findById(1L)).thenReturn(Optional.of(dummyTask));
        when(taskRepository.save(dummyTask)).thenReturn(dummyTask);
        when(projectRepository.findById(1L)).thenReturn(Optional.of(dummyProject));

        Task result  = taskService.addTaskToProject(1L, 1L);

        assertEquals(dummyProject, result.getProject());
    }

    @Test
    void addTaskToProject_ThrowsException_IfTaskDoesntExist()
    {
        Project dummyProject  = new Project();
        dummyProject.setId(1L);
        dummyProject.setName("TaskHub");

        when(taskRepository.findById(99L)).thenReturn(Optional.empty());
        when(projectRepository.findById(1L)).thenReturn(Optional.of(dummyProject));


        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            taskService.addTaskToProject(99L, 1L);
        });

        assertTrue(exception.getMessage().contains("Task nicht gefunden"));
    }

    @Test
    void addTaskToProject_ThrowsException_IfProjectDoesntExist()
    {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException exception  = assertThrows(RuntimeException.class, () -> {
            taskService.addTaskToProject(1L,  99L);
        });

        assertTrue(exception.getMessage().contains("Projekt nicht gefunden"));
    }

    // =============================
    // Tests für removeTaskFromProject()
    // =============================

   /* @Test
    void removeTaskFromProject_RemovesProject()
    {
        Project dummyProject  = new Project();
        dummyProject.setId(1L);
        dummyProject.setName("TaskHub");

        Task dummyTask = new Task();
        dummyTask.setId(1L);
        dummyTask.setName("Aufgabe1");
        dummyTask.setProject(dummyProject);

        when(taskRepository.findById(1L)).thenReturn(Optional.of(dummyTask));
        when(taskRepository.save(dummyTask)).thenReturn(dummyTask);

        Task result = taskService.removeTaskFromProject(1L);

        assertNull(result.getProject());
    } */

    /**
     * Aufgabe A04
     *
     * TaskService.createTask(TaskCreateDto dto) baut aus dem DTO eine neue Task-Entität
     * und speichert sie.
     *
     * TaskCreateDto(name, description, dueDate, projectId, responsibleUserId)
     * projectId und responsibleUserId sind optional (dürfen null sein).
     */
    @Nested
    class CreateTask {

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

    /**
     * Aufgabe A10
     *
     * TaskService.getTasksByProject(Long projectId)
     */
    @Nested
    class TasksByProject {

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

    /**
     * Aufgabe A03 (vorher in ServiceExceptionsTest)
     *
     * Prüft, dass die spezifischen Exceptions geworfen werden statt einer allgemeinen RuntimeException.
     */
    @Nested
    class Exceptions {

        @Test
        void getTaskById_ThrowsResourceNotFound() {
            when(taskRepository.findById(99L)).thenReturn(Optional.empty());
            assertThrows(ResourceNotFoundException.class, () -> taskService.getTaskById(99L));
        }

        @Test
        void deleteTask_ThrowsResourceNotFound() {
            when(taskRepository.existsById(99L)).thenReturn(false);
            assertThrows(ResourceNotFoundException.class, () -> taskService.deleteTask(99L));
        }

        @Test
        void updateTaskProgress_ThrowsResourceNotFound() {
            when(taskRepository.findById(99L)).thenReturn(Optional.empty());
            assertThrows(ResourceNotFoundException.class,
                    () -> taskService.updateTaskProgress(99L, org.taskhub.tasks.TaskProgress.DONE));
        }
    }
}
