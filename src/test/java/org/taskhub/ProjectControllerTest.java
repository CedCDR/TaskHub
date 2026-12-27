package org.taskhub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.taskhub.config.SecurityConfig;
import org.taskhub.exception.ConflictException;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.Project;
import org.taskhub.projects.ProjectController;
import org.taskhub.projects.ProjectProgress;
import org.taskhub.projects.ProjectService;
import org.taskhub.projects.dto.ProjectCreateDto;
import org.taskhub.users.User;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Aufgabe A09
 *
 * ProjectController unter /api/v1/projects.
 */
@WebMvcTest(ProjectController.class)
@Import(SecurityConfig.class)
class ProjectControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private ProjectService projectService;

    private Project project(Long id, String name) {
        Project p = new Project();
        p.setId(id);
        p.setName(name);
        p.setProjectNumber(1000L + id);
        p.setIsActive(true);
        p.setProgress(ProjectProgress.ACTIVE);
        return p;
    }

    private User user(Long id, String firstName) {
        User u = new User();
        u.setId(id);
        u.setFirstName(firstName);
        return u;
    }

    // ============ GET ============

    @Test
    void getProjectById_Returns200AndDetailDto() throws Exception {
        Project p = project(1L, "TaskHub");
        p.setProjectLead(user(5L, "Cedric"));
        p.addUser(user(2L, "Alice"));
        when(projectService.getProjectById(1L)).thenReturn(p);

        mockMvc.perform(get("/api/v1/projects/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("TaskHub"))
                .andExpect(jsonPath("$.projectNumber").value(1001))
                .andExpect(jsonPath("$.isActive").value(true))
                .andExpect(jsonPath("$.progress").value("ACTIVE"))
                .andExpect(jsonPath("$.projectLead.firstName").value("Cedric"))
                .andExpect(jsonPath("$.assignedUsers", hasSize(1)))
                .andExpect(jsonPath("$.assignedUsers[0].firstName").value("Alice"));
    }

    @Test
    void getProjectById_Returns404_WhenMissing() throws Exception {
        when(projectService.getProjectById(99L))
                .thenThrow(new ResourceNotFoundException("Projekt nicht gefunden mit der ID: 99"));

        mockMvc.perform(get("/api/v1/projects/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Projekt nicht gefunden mit der ID: 99"));
    }

    @Test
    void getAllProjects_Returns200AndSummaryList() throws Exception {
        when(projectService.getAllProjects()).thenReturn(List.of(project(1L, "A"), project(2L, "B")));

        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("A"))
                .andExpect(jsonPath("$[1].name").value("B"))
                // Summary enthält KEINE Mitarbeiterliste
                .andExpect(jsonPath("$[0].assignedUsers").doesNotExist());
    }

    // ============ POST ============

    @Test
    void createProject_Returns201WithLocation() throws Exception {
        when(projectService.createProject(any(ProjectCreateDto.class))).thenReturn(project(3L, "Neu"));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Neu","projectNumber":1003}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/projects/3"))
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.name").value("Neu"));
    }

    @Test
    void createProject_Returns400_WhenNameBlank() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","projectNumber":1003}
                                """))
                .andExpect(status().isBadRequest());

        verify(projectService, never()).createProject(any());
    }

    @Test
    void createProject_Returns400_WhenProjectNumberMissing() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Neu"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createProject_Returns409_WhenProjectNumberTaken() throws Exception {
        when(projectService.createProject(any(ProjectCreateDto.class)))
                .thenThrow(new ConflictException("Projektnummer bereits vergeben: 1003"));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Neu","projectNumber":1003}
                                """))
                .andExpect(status().isConflict());
    }

    // ============ DELETE ============

    @Test
    void deleteProject_Returns204() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/1"))
                .andExpect(status().isNoContent());

        verify(projectService).deleteProject(1L);
    }

    @Test
    void deleteProject_Returns404_WhenMissing() throws Exception {
        doThrow(new ResourceNotFoundException("Projekt nicht gefunden mit der ID: 99"))
                .when(projectService).deleteProject(99L);

        mockMvc.perform(delete("/api/v1/projects/99"))
                .andExpect(status().isNotFound());
    }

    // ============ PATCH progress ============

    @Test
    void updateProgress_Returns200() throws Exception {
        Project p = project(1L, "TaskHub");
        p.setProgress(ProjectProgress.COMPLETED);
        p.setIsActive(false);
        when(projectService.updateProjectProgress(1L, ProjectProgress.COMPLETED)).thenReturn(p);

        mockMvc.perform(patch("/api/v1/projects/1/progress")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"progress":"COMPLETED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progress").value("COMPLETED"))
                .andExpect(jsonPath("$.isActive").value(false));
    }

    @Test
    void updateProgress_Returns400_WhenProgressMissing() throws Exception {
        mockMvc.perform(patch("/api/v1/projects/1/progress")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ============ Projektleitung ============

    @Test
    void assignLead_Returns200() throws Exception {
        Project p = project(1L, "TaskHub");
        p.setProjectLead(user(5L, "Cedric"));
        when(projectService.assignLeadToProject(1L, 5L)).thenReturn(p);

        mockMvc.perform(put("/api/v1/projects/1/lead/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectLead.id").value(5));
    }

    @Test
    void removeLead_Returns200() throws Exception {
        when(projectService.removeLeadFromProject(1L)).thenReturn(project(1L, "TaskHub"));

        mockMvc.perform(delete("/api/v1/projects/1/lead"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectLead").value(nullValue()));
    }

    // ============ Mitarbeiter ============

    @Test
    void addUser_Returns200() throws Exception {
        Project p = project(1L, "TaskHub");
        p.addUser(user(2L, "Alice"));
        when(projectService.addUserToProject(1L, 2L)).thenReturn(p);

        mockMvc.perform(put("/api/v1/projects/1/users/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedUsers", hasSize(1)))
                .andExpect(jsonPath("$.assignedUsers[0].id").value(2));
    }

    @Test
    void addUser_Returns404_WhenUserMissing() throws Exception {
        when(projectService.addUserToProject(1L, 99L))
                .thenThrow(new ResourceNotFoundException("User nicht gefunden mit der ID: 99"));

        mockMvc.perform(put("/api/v1/projects/1/users/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void removeUser_Returns200() throws Exception {
        when(projectService.removeUserFromProject(1L, 2L)).thenReturn(project(1L, "TaskHub"));

        mockMvc.perform(delete("/api/v1/projects/1/users/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedUsers", hasSize(0)));
    }
}
