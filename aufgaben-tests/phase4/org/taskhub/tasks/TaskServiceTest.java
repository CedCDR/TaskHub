package org.taskhub.tasks;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.Project;
import org.taskhub.projects.ProjectRepository;
import org.taskhub.roles.Role;
import org.taskhub.tasks.dto.TaskCreateDto;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Aufgabe A16
 *
 * TaskService.createTask(TaskCreateDto dto, String creatorEmail): Nur Mitglieder (oder Admins)
 * dürfen Tasks in einem Projekt anlegen. Neue Tests für deinen bestehenden TaskServiceTest.
 */
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock private TaskRepository taskRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProjectRepository projectRepository;

    @InjectMocks private TaskService taskService;

    private User user(Long id, String email, String... roles) {
        User u = new User();
        u.setId(id);
        u.setEmail(email);
        for (String name : roles) {
            Role r = new Role();
            r.setName(name);
            u.addRole(r);
        }
        return u;
    }

    private Project project(Long id, User... members) {
        Project p = new Project();
        p.setId(id);
        for (User m : members) {
            p.addUser(m);
        }
        return p;
    }

    @Nested
    class A16_TaskAnlegenMitBerechtigung {

        @Test
        void createTask_WithoutProject_NeedsNoMembershipCheck() {
            when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

            Task result = taskService.createTask(
                    new TaskCreateDto("Aufgabe", null, null, null, null), "alice@taskhub.local");

            assertEquals("Aufgabe", result.getName());
            verifyNoInteractions(userRepository, projectRepository);
        }

        @Test
        void createTask_MemberOfProject_SavesTask() {
            User alice = user(7L, "alice@taskhub.local", "EMPLOYEE");
            Project p = project(3L, alice);
            when(userRepository.findByEmail("alice@taskhub.local")).thenReturn(Optional.of(alice));
            when(projectRepository.findById(3L)).thenReturn(Optional.of(p));
            when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

            Task result = taskService.createTask(
                    new TaskCreateDto("Aufgabe", null, null, 3L, null), "alice@taskhub.local");

            assertSame(p, result.getProject());
            verify(taskRepository).save(any(Task.class));
        }

        @Test
        void createTask_NotMemberOfProject_ThrowsAccessDenied_AndSavesNothing() {
            User alice = user(7L, "alice@taskhub.local", "EMPLOYEE");
            Project p = project(3L, user(8L, "bob@taskhub.local", "EMPLOYEE"));
            when(userRepository.findByEmail("alice@taskhub.local")).thenReturn(Optional.of(alice));
            when(projectRepository.findById(3L)).thenReturn(Optional.of(p));

            assertThrows(AccessDeniedException.class, () -> taskService.createTask(
                    new TaskCreateDto("Aufgabe", null, null, 3L, null), "alice@taskhub.local"));

            verify(taskRepository, never()).save(any());
        }

        @Test
        void createTask_AdminWithoutMembership_SavesTask() {
            User admin = user(1L, "admin@taskhub.local", "ADMIN");
            Project p = project(3L);
            when(userRepository.findByEmail("admin@taskhub.local")).thenReturn(Optional.of(admin));
            when(projectRepository.findById(3L)).thenReturn(Optional.of(p));
            when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

            Task result = taskService.createTask(
                    new TaskCreateDto("Aufgabe", null, null, 3L, null), "admin@taskhub.local");

            assertSame(p, result.getProject());
        }

        @Test
        void createTask_ProjectMissing_ThrowsNotFound_AndSavesNothing() {
            lenient().when(userRepository.findByEmail("alice@taskhub.local"))
                    .thenReturn(Optional.of(user(7L, "alice@taskhub.local", "EMPLOYEE")));
            when(projectRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> taskService.createTask(
                    new TaskCreateDto("Aufgabe", null, null, 99L, null), "alice@taskhub.local"));

            verify(taskRepository, never()).save(any());
        }
    }
}
