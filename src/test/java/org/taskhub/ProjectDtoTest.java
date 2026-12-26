package org.taskhub;

import org.junit.jupiter.api.Test;
import org.taskhub.projects.Project;
import org.taskhub.projects.ProjectProgress;
import org.taskhub.projects.dto.ProjectDetailDto;
import org.taskhub.projects.dto.ProjectSummaryDto;
import org.taskhub.users.User;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Aufgabe A07
 *
 * ProjectSummaryDto / ProjectDetailDto mit fromEntity(),
 * plus die Hilfsmethoden addUser()/removeUser() an der Project-Entität.
 */
class ProjectDtoTest {

    private User user(Long id, String firstName) {
        User u = new User();
        u.setId(id);
        u.setFirstName(firstName);
        u.setLastName("Test");
        return u;
    }

    private Project project() {
        Project p = new Project();
        p.setId(1L);
        p.setName("TaskHub");
        p.setProjectNumber(1001L);
        p.setIsActive(true);
        p.setProgress(ProjectProgress.ACTIVE);
        return p;
    }

    // ============ Project.addUser / removeUser ============

    @Test
    void addUser_AddsUserToAssignedUsers() {
        Project p = project();
        User alice = user(2L, "Alice");

        p.addUser(alice);

        assertEquals(1, p.getAssignedUsers().size());
        assertTrue(p.getAssignedUsers().contains(alice));
    }

    @Test
    void addUser_SameUserTwice_IsStoredOnce() {
        Project p = project();
        User alice = user(2L, "Alice");

        p.addUser(alice);
        p.addUser(alice);

        assertEquals(1, p.getAssignedUsers().size());
    }

    @Test
    void removeUser_RemovesUserFromAssignedUsers() {
        Project p = project();
        User alice = user(2L, "Alice");
        p.addUser(alice);

        p.removeUser(alice);

        assertTrue(p.getAssignedUsers().isEmpty());
    }

    // ============ ProjectSummaryDto ============

    @Test
    void summaryDto_MapsFields() {
        Project p = project();
        p.setProjectLead(user(5L, "Cedric"));

        ProjectSummaryDto dto = ProjectSummaryDto.fromEntity(p);

        assertEquals(1L, dto.id());
        assertEquals("TaskHub", dto.name());
        assertEquals(1001L, dto.projectNumber());
        assertEquals(ProjectProgress.ACTIVE, dto.progress());
        assertEquals(5L, dto.projectLead().id());
        assertEquals("Cedric", dto.projectLead().firstName());
    }

    @Test
    void summaryDto_HandlesMissingLead() {
        ProjectSummaryDto dto = ProjectSummaryDto.fromEntity(project());

        assertNull(dto.projectLead());
    }

    // ============ ProjectDetailDto ============

    @Test
    void detailDto_MapsFieldsAndUsers() {
        Project p = project();
        p.setProjectLead(user(5L, "Cedric"));
        p.addUser(user(2L, "Alice"));
        p.addUser(user(3L, "Bob"));

        ProjectDetailDto dto = ProjectDetailDto.fromEntity(p);

        assertEquals(1L, dto.id());
        assertEquals("TaskHub", dto.name());
        assertEquals(1001L, dto.projectNumber());
        assertEquals(true, dto.isActive());
        assertEquals(ProjectProgress.ACTIVE, dto.progress());
        assertEquals(5L, dto.projectLead().id());
        assertEquals(2, dto.assignedUsers().size());
        assertTrue(dto.assignedUsers().stream().anyMatch(u -> u.firstName().equals("Alice")));
        assertTrue(dto.assignedUsers().stream().anyMatch(u -> u.firstName().equals("Bob")));
    }

    @Test
    void detailDto_HandlesMissingLeadAndNoUsers() {
        ProjectDetailDto dto = ProjectDetailDto.fromEntity(project());

        assertNull(dto.projectLead());
        assertNotNull(dto.assignedUsers());
        assertTrue(dto.assignedUsers().isEmpty());
    }
}
