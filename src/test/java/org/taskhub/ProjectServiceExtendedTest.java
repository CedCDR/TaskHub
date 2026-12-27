package org.taskhub;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskhub.exception.ConflictException;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.Project;
import org.taskhub.projects.ProjectProgress;
import org.taskhub.projects.ProjectRepository;
import org.taskhub.projects.ProjectService;
import org.taskhub.projects.dto.ProjectCreateDto;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
    // ProjectCreateDto(name, projectNumber, projectLeadId, assignedUserIds)

    @Test
    void createProject_MapsDtoAndSetsDefaults() {
        when(projectRepository.existsByProjectNumber(1001L)).thenReturn(false);
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        projectService.createProject(new ProjectCreateDto("TaskHub", 1001L, null, null));

        ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);
        verify(projectRepository).save(captor.capture());
        Project saved = captor.getValue();

        assertEquals("TaskHub", saved.getName());
        assertEquals(1001L, saved.getProjectNumber());
        assertEquals(ProjectProgress.ACTIVE, saved.getProgress());
        assertEquals(true, saved.getIsActive());
        assertNull(saved.getProjectLead());
        assertTrue(saved.getAssignedUsers().isEmpty());
        // Ohne Leitung und Mitglieder muss kein User geladen werden
        verifyNoInteractions(userRepository);
    }

    @Test
    void createProject_ThrowsConflict_WhenProjectNumberExists() {
        when(projectRepository.existsByProjectNumber(1001L)).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> projectService.createProject(new ProjectCreateDto("TaskHub", 1001L, 5L, Set.of(2L, 3L))));

        verify(projectRepository, never()).save(any());
        // Die Projektnummer wird ZUERST geprüft: bei 409 werden gar keine User geladen
        verifyNoInteractions(userRepository);
    }

    @Test
    void createProject_EmptyMemberSet_BehavesLikeNull() {
        when(projectRepository.existsByProjectNumber(1001L)).thenReturn(false);
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        Project result = projectService.createProject(new ProjectCreateDto("TaskHub", 1001L, null, Set.of()));

        assertTrue(result.getAssignedUsers().isEmpty());
        verifyNoInteractions(userRepository);
    }

    @Test
    void createProject_WithLead_SetsLeadAndAddsLeadAsMember() {
        User lead = user(5L);
        when(projectRepository.existsByProjectNumber(1001L)).thenReturn(false);
        when(userRepository.findById(5L)).thenReturn(Optional.of(lead));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        Project result = projectService.createProject(new ProjectCreateDto("TaskHub", 1001L, 5L, null));

        assertSame(lead, result.getProjectLead());
        // Die Leitung ist automatisch auch Mitglied
        assertEquals(1, result.getAssignedUsers().size());
        assertTrue(result.getAssignedUsers().contains(lead));
    }

    @Test
    void createProject_WithMembers_AddsAllMembers() {
        User alice = user(2L);
        User bob = user(3L);
        when(projectRepository.existsByProjectNumber(1001L)).thenReturn(false);
        when(userRepository.findAllById(any())).thenReturn(List.of(alice, bob));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        Project result = projectService.createProject(new ProjectCreateDto("TaskHub", 1001L, null, Set.of(2L, 3L)));

        assertNull(result.getProjectLead());
        assertEquals(2, result.getAssignedUsers().size());
        assertTrue(result.getAssignedUsers().contains(alice));
        assertTrue(result.getAssignedUsers().contains(bob));
        // Alle Mitglieder mit EINER Abfrage laden, nicht einzeln
        verify(userRepository, times(1)).findAllById(any());
        verify(userRepository, never()).findById(any());
    }

    @Test
    void createProject_WithLeadAndMembers_LeadIsNotDuplicated() {
        User alice = user(2L);
        User bob = user(3L);
        when(projectRepository.existsByProjectNumber(1001L)).thenReturn(false);
        // Alice ist Leitung UND steht in der Mitgliederliste
        when(userRepository.findById(2L)).thenReturn(Optional.of(alice));
        when(userRepository.findAllById(any())).thenReturn(List.of(alice, bob));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        Project result = projectService.createProject(new ProjectCreateDto("TaskHub", 1001L, 2L, Set.of(2L, 3L)));

        assertSame(alice, result.getProjectLead());
        assertEquals(2, result.getAssignedUsers().size());
    }

    @Test
    void createProject_WithLeadAndOtherMembers_ContainsAll() {
        User alice = user(2L);
        User bob = user(3L);
        User lead = user(5L);
        when(projectRepository.existsByProjectNumber(1001L)).thenReturn(false);
        when(userRepository.findById(5L)).thenReturn(Optional.of(lead));
        when(userRepository.findAllById(any())).thenReturn(List.of(alice, bob));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        Project result = projectService.createProject(new ProjectCreateDto("TaskHub", 1001L, 5L, Set.of(2L, 3L)));

        assertEquals(3, result.getAssignedUsers().size());
        assertTrue(result.getAssignedUsers().containsAll(List.of(alice, bob, lead)));
    }

    @Test
    void createProject_UnknownLead_ThrowsNotFound_AndSavesNothing() {
        when(projectRepository.existsByProjectNumber(1001L)).thenReturn(false);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> projectService.createProject(new ProjectCreateDto("TaskHub", 1001L, 99L, null)));

        verify(projectRepository, never()).save(any());
    }

    @Test
    void createProject_UnknownMember_ThrowsNotFound_AndSavesNothing() {
        when(projectRepository.existsByProjectNumber(1001L)).thenReturn(false);
        // Angefragt: 2 und 99. Gefunden wird nur 2 -> findAllById liefert weniger zurück als angefragt
        when(userRepository.findAllById(any())).thenReturn(List.of(user(2L)));

        assertThrows(ResourceNotFoundException.class,
                () -> projectService.createProject(new ProjectCreateDto("TaskHub", 1001L, null, Set.of(2L, 99L))));

        verify(projectRepository, never()).save(any());
    }

    // ============ assignLeadToProject ============

    @Test
    void assignLeadToProject_AlsoAddsLeadAsMember() {
        Project p = project(1L);
        User lead = user(5L);
        when(projectRepository.findById(1L)).thenReturn(Optional.of(p));
        when(userRepository.findById(5L)).thenReturn(Optional.of(lead));
        when(projectRepository.save(p)).thenReturn(p);

        Project result = projectService.assignLeadToProject(1L, 5L);

        assertSame(lead, result.getProjectLead());
        assertTrue(result.getAssignedUsers().contains(lead));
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
