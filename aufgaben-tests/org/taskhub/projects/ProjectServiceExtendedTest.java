package org.taskhub.projects;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskhub.exception.ConflictException;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.dto.ProjectCreateDto;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Aufgabe A08
 *
 * Neue bzw. geänderte Methoden im ProjectService.
 */
@ExtendWith(MockitoExtension.class)
class ProjectServiceExtendedTest {

    @Mock private ProjectRepository projectRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private ProjectService projectService;

    private Project project(Long id) {
        Project p = new Project();
        p.setId(id);
        p.setName("TaskHub");
        p.setProjectNumber(1001L);
        return p;
    }

    private User user(Long id) {
        User u = new User();
        u.setId(id);
        u.setFirstName("User" + id);
        return u;
    }

    // ============ getAllProjects ============

    @Test
    void getAllProjects_ReturnsAllFromRepository() {
        when(projectRepository.findAll()).thenReturn(List.of(project(1L), project(2L)));

        List<Project> result = projectService.getAllProjects();

        assertEquals(2, result.size());
    }

    // ============ createProject(ProjectCreateDto) ============

    @Test
    void createProject_MapsDtoAndSetsDefaults() {
        when(projectRepository.existsByProjectNumber(1001L)).thenReturn(false);
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        projectService.createProject(new ProjectCreateDto("TaskHub", 1001L));

        ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);
        verify(projectRepository).save(captor.capture());
        Project saved = captor.getValue();

        assertEquals("TaskHub", saved.getName());
        assertEquals(1001L, saved.getProjectNumber());
        assertEquals(ProjectProgress.ACTIVE, saved.getProgress());
        assertEquals(true, saved.getIsActive());
        assertNull(saved.getProjectLead());
    }

    @Test
    void createProject_ThrowsConflict_WhenProjectNumberExists() {
        when(projectRepository.existsByProjectNumber(1001L)).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> projectService.createProject(new ProjectCreateDto("TaskHub", 1001L)));

        verify(projectRepository, never()).save(any());
    }

    // ============ updateProjectProgress ============

    @Test
    void updateProjectProgress_SetsInactive_WhenCompleted() {
        Project p = project(1L);
        p.setIsActive(true);
        when(projectRepository.findById(1L)).thenReturn(Optional.of(p));
        when(projectRepository.save(p)).thenReturn(p);

        Project result = projectService.updateProjectProgress(1L, ProjectProgress.COMPLETED);

        assertEquals(false, result.getIsActive());
    }

    // ============ addUserToProject ============

    @Test
    void addUserToProject_AddsUser() {
        Project p = project(1L);
        User alice = user(2L);
        when(projectRepository.findById(1L)).thenReturn(Optional.of(p));
        when(userRepository.findById(2L)).thenReturn(Optional.of(alice));
        when(projectRepository.save(p)).thenReturn(p);

        Project result = projectService.addUserToProject(1L, 2L);

        assertTrue(result.getAssignedUsers().contains(alice));
        verify(projectRepository).save(p);
    }

    @Test
    void addUserToProject_ThrowsNotFound_WhenProjectMissing() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());
        lenient().when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L)));

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> projectService.addUserToProject(99L, 2L));
        assertTrue(ex.getMessage().contains("Projekt nicht gefunden"));
    }

    @Test
    void addUserToProject_ThrowsNotFound_WhenUserMissing() {
        lenient().when(projectRepository.findById(1L)).thenReturn(Optional.of(project(1L)));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> projectService.addUserToProject(1L, 99L));
        assertTrue(ex.getMessage().contains("User nicht gefunden"));
        verify(projectRepository, never()).save(any());
    }

    // ============ removeUserFromProject ============

    @Test
    void removeUserFromProject_RemovesUser() {
        Project p = project(1L);
        User alice = user(2L);
        User bob = user(3L);
        p.addUser(alice);
        p.addUser(bob);
        when(projectRepository.findById(1L)).thenReturn(Optional.of(p));
        lenient().when(userRepository.findById(2L)).thenReturn(Optional.of(alice));
        when(projectRepository.save(p)).thenReturn(p);

        Project result = projectService.removeUserFromProject(1L, 2L);

        assertEquals(1, result.getAssignedUsers().size());
        assertTrue(result.getAssignedUsers().contains(bob));
    }

    @Test
    void removeUserFromProject_ThrowsNotFound_WhenProjectMissing() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());
        lenient().when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L)));

        assertThrows(ResourceNotFoundException.class,
                () -> projectService.removeUserFromProject(99L, 2L));
    }
}
