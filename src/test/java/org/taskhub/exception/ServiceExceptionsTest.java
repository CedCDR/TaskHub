package org.taskhub.exception;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.taskhub.projects.ProjectRepository;
import org.taskhub.projects.ProjectService;
import org.taskhub.roles.RoleRepository;
import org.taskhub.tasks.TaskRepository;
import org.taskhub.tasks.TaskService;
import org.taskhub.users.UserRepository;
import org.taskhub.users.UserService;
import org.taskhub.users.dto.UserCreateDto;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * Aufgabe A03
 *
 * Prüft, dass die Services die neuen, spezifischen Exceptions werfen
 * statt einer allgemeinen RuntimeException.
 */
@ExtendWith(MockitoExtension.class)
class ServiceExceptionsTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private TaskRepository taskRepository;
    @Mock private ProjectRepository projectRepository;

    @InjectMocks private UserService userService;
    @InjectMocks private TaskService taskService;
    @InjectMocks private ProjectService projectService;

    // ---------- UserService ----------

    @Test
    void getUserById_ThrowsResourceNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> userService.getUserById(99L));
    }

    @Test
    void deleteUser_ThrowsResourceNotFound() {
        when(userRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> userService.deleteUser(99L));
    }

    @Test
    void assignRoleToUser_ThrowsResourceNotFound_WhenUserMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> userService.assignRoleToUser(99L, 1L));
    }

    @Test
    void createUser_ThrowsConflict_WhenEmailExists() {
        UserCreateDto dto = new UserCreateDto("Cedric", "Abissa", "test@example.com", "Test1234");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> userService.createUser(dto));
    }

    // ---------- TaskService ----------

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

    // ---------- ProjectService ----------

    @Test
    void getProjectById_ThrowsResourceNotFound() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> projectService.getProjectById(99L));
    }

    @Test
    void deleteProject_ThrowsResourceNotFound() {
        when(projectRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> projectService.deleteProject(99L));
    }

    @Test
    void removeLeadFromProject_ThrowsResourceNotFound() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> projectService.removeLeadFromProject(99L));
    }
}
