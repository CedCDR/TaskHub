package org.taskhub.projects;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.dto.ProjectStatisticsDto;
import org.taskhub.roles.Role;
import org.taskhub.tasks.TaskProgress;
import org.taskhub.tasks.TaskRepository;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Aufgaben A16 und A17
 *
 * Neue Tests für deinen bestehenden ProjectServiceTest. Übernimm die @Nested-Klassen und den
 * @Mock für das TaskRepository.
 */
@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock private ProjectRepository projectRepository;
    @Mock private UserRepository userRepository;
    @Mock private TaskRepository taskRepository;

    @InjectMocks private ProjectService projectService;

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

    private Project project(Long id) {
        Project p = new Project();
        p.setId(id);
        p.setName("Projekt " + id);
        p.setProjectNumber(1000L + id);
        return p;
    }

    @Nested
    class A16_Sichtbarkeit {

        @Test
        void getVisibleProjects_Admin_GetsAllProjects() {
            when(userRepository.findByEmail("admin@taskhub.local"))
                    .thenReturn(Optional.of(user(1L, "admin@taskhub.local", "ADMIN")));
            when(projectRepository.findAll()).thenReturn(List.of(project(1L), project(2L)));

            List<Project> result = projectService.getVisibleProjects("admin@taskhub.local");

            assertEquals(2, result.size());
            verify(projectRepository, never()).findByAssignedUsersId(anyLong());
        }

        @Test
        void getVisibleProjects_Employee_GetsOnlyOwnProjects() {
            when(userRepository.findByEmail("alice@taskhub.local"))
                    .thenReturn(Optional.of(user(7L, "alice@taskhub.local", "EMPLOYEE")));
            when(projectRepository.findByAssignedUsersId(7L)).thenReturn(List.of(project(1L)));

            List<Project> result = projectService.getVisibleProjects("alice@taskhub.local");

            assertEquals(1, result.size());
            verify(projectRepository, never()).findAll();
        }

        @Test
        void getVisibleProjects_UnknownUser_ThrowsNotFound() {
            when(userRepository.findByEmail("niemand@taskhub.local")).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                    () -> projectService.getVisibleProjects("niemand@taskhub.local"));
        }

        @Test
        void getVisibleProject_Member_ReturnsProject() {
            User alice = user(7L, "alice@taskhub.local", "EMPLOYEE");
            Project p = project(1L);
            p.addUser(alice);
            when(userRepository.findByEmail("alice@taskhub.local")).thenReturn(Optional.of(alice));
            when(projectRepository.findById(1L)).thenReturn(Optional.of(p));

            assertSame(p, projectService.getVisibleProject(1L, "alice@taskhub.local"));
        }

        @Test
        void getVisibleProject_AdminWithoutMembership_ReturnsProject() {
            when(userRepository.findByEmail("admin@taskhub.local"))
                    .thenReturn(Optional.of(user(1L, "admin@taskhub.local", "ADMIN")));
            when(projectRepository.findById(1L)).thenReturn(Optional.of(project(1L)));

            assertNotNull(projectService.getVisibleProject(1L, "admin@taskhub.local"));
        }

        @Test
        void getVisibleProject_NotMember_ThrowsAccessDenied() {
            Project p = project(1L);
            p.addUser(user(8L, "bob@taskhub.local", "EMPLOYEE"));
            when(userRepository.findByEmail("alice@taskhub.local"))
                    .thenReturn(Optional.of(user(7L, "alice@taskhub.local", "EMPLOYEE")));
            when(projectRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(AccessDeniedException.class,
                    () -> projectService.getVisibleProject(1L, "alice@taskhub.local"));
        }

        @Test
        void getVisibleProject_ProjectMissing_ThrowsNotFound() {
            lenient().when(userRepository.findByEmail("alice@taskhub.local"))
                    .thenReturn(Optional.of(user(7L, "alice@taskhub.local", "EMPLOYEE")));
            when(projectRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                    () -> projectService.getVisibleProject(99L, "alice@taskhub.local"));
        }
    }

    @Nested
    class A17_Statistik {

        @Test
        void getProjectStatistics_CountsTasksAndCalculatesPercent() {
            when(projectRepository.existsById(1L)).thenReturn(true);
            when(taskRepository.countByProjectId(1L)).thenReturn(4L);
            when(taskRepository.countByProjectIdAndProgress(1L, TaskProgress.DONE)).thenReturn(1L);

            ProjectStatisticsDto stats = projectService.getProjectStatistics(1L);

            assertEquals(4, stats.totalTasks());
            assertEquals(1, stats.doneTasks());
            assertEquals(25, stats.percentDone());
        }

        @Test
        void getProjectStatistics_RoundsDown() {
            when(projectRepository.existsById(1L)).thenReturn(true);
            when(taskRepository.countByProjectId(1L)).thenReturn(3L);
            when(taskRepository.countByProjectIdAndProgress(1L, TaskProgress.DONE)).thenReturn(2L);

            // 2 von 3 = 66,67 % -> 66
            assertEquals(66, projectService.getProjectStatistics(1L).percentDone());
        }

        @Test
        void getProjectStatistics_NoTasks_IsZeroPercent() {
            when(projectRepository.existsById(1L)).thenReturn(true);
            when(taskRepository.countByProjectId(1L)).thenReturn(0L);
            when(taskRepository.countByProjectIdAndProgress(1L, TaskProgress.DONE)).thenReturn(0L);

            // Keine Division durch 0!
            ProjectStatisticsDto stats = projectService.getProjectStatistics(1L);

            assertEquals(0, stats.totalTasks());
            assertEquals(0, stats.percentDone());
        }

        @Test
        void getProjectStatistics_AllDone_Is100Percent() {
            when(projectRepository.existsById(1L)).thenReturn(true);
            when(taskRepository.countByProjectId(1L)).thenReturn(5L);
            when(taskRepository.countByProjectIdAndProgress(1L, TaskProgress.DONE)).thenReturn(5L);

            assertEquals(100, projectService.getProjectStatistics(1L).percentDone());
        }

        @Test
        void getProjectStatistics_ProjectMissing_ThrowsNotFound_AndCountsNothing() {
            when(projectRepository.existsById(99L)).thenReturn(false);

            assertThrows(ResourceNotFoundException.class, () -> projectService.getProjectStatistics(99L));
            verifyNoInteractions(taskRepository);
        }
    }
}
