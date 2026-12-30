package org.taskhub.projects;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.taskhub.config.SecurityConfig;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.dto.ProjectCreateDto;
import org.taskhub.projects.dto.ProjectStatisticsDto;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Aufgaben A15, A16 und A17
 *
 * Neue Tests für deinen bestehenden ProjectControllerTest. Übernimm die @Nested-Klassen.
 * Deine alten Tests brauchen danach @WithMockUser(roles = "ADMIN") an der Testklasse, und die
 * alten GET-Tests werden durch A16_Sichtbarkeit ersetzt.
 */
@WebMvcTest(ProjectController.class)
@Import(SecurityConfig.class)
class ProjectControllerTest {

    private static final String VALID_PROJECT_JSON = """
            {"name":"Neu","projectNumber":1003}
            """;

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

    @Nested
    @WithMockUser(roles = "EMPLOYEE")
    class A15_AlsMitarbeiter {

        @Test
        void createProject_Returns403_AndServiceNotCalled() throws Exception {
            mockMvc.perform(post("/api/v1/projects")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_PROJECT_JSON))
                    .andExpect(status().isForbidden());

            verify(projectService, never()).createProject(any());
        }

        @Test
        void deleteProject_Returns403() throws Exception {
            mockMvc.perform(delete("/api/v1/projects/1"))
                    .andExpect(status().isForbidden());

            verify(projectService, never()).deleteProject(anyLong());
        }

        @Test
        void updateProgress_Returns403() throws Exception {
            // Archivieren = Status auf COMPLETED/INACTIVE setzen, das darf nur die Projektleitung
            mockMvc.perform(patch("/api/v1/projects/1/progress")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"progress":"COMPLETED"}
                                    """))
                    .andExpect(status().isForbidden());

            verify(projectService, never()).updateProjectProgress(anyLong(), any());
        }

        @Test
        void addUserToProject_Returns403() throws Exception {
            mockMvc.perform(put("/api/v1/projects/1/users/2"))
                    .andExpect(status().isForbidden());

            verify(projectService, never()).addUserToProject(anyLong(), anyLong());
        }

        @Test
        void assignLead_Returns403() throws Exception {
            mockMvc.perform(put("/api/v1/projects/1/lead/2"))
                    .andExpect(status().isForbidden());

            verify(projectService, never()).assignLeadToProject(anyLong(), anyLong());
        }
    }

    @Nested
    class A15_AlsProjektleitungOderAdmin {

        @Test
        @WithMockUser(roles = "PROJECT_LEAD")
        void createProject_AsProjectLead_Returns201() throws Exception {
            when(projectService.createProject(any(ProjectCreateDto.class))).thenReturn(project(3L, "Neu"));

            mockMvc.perform(post("/api/v1/projects")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_PROJECT_JSON))
                    .andExpect(status().isCreated());
        }

        @Test
        @WithMockUser(roles = "PROJECT_LEAD")
        void addUserToProject_AsProjectLead_Returns200() throws Exception {
            when(projectService.addUserToProject(1L, 2L)).thenReturn(project(1L, "TaskHub"));

            mockMvc.perform(put("/api/v1/projects/1/users/2"))
                    .andExpect(status().isOk());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        void deleteProject_AsAdmin_Returns204() throws Exception {
            mockMvc.perform(delete("/api/v1/projects/1"))
                    .andExpect(status().isNoContent());

            verify(projectService).deleteProject(1L);
        }
    }

    @Nested
    @WithMockUser(username = "alice@taskhub.local", roles = "EMPLOYEE")
    class A16_Sichtbarkeit {

        @Test
        void getAllProjects_ReturnsVisibleProjectsOfLoggedInUser() throws Exception {
            when(projectService.getVisibleProjects("alice@taskhub.local"))
                    .thenReturn(List.of(project(1L, "TaskHub"), project(2L, "Website")));

            mockMvc.perform(get("/api/v1/projects"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)));

            // Die E-Mail kommt aus dem Login, nicht aus dem Request
            verify(projectService).getVisibleProjects("alice@taskhub.local");
            verify(projectService, never()).getAllProjects();
        }

        @Test
        void getProjectById_AsMember_Returns200() throws Exception {
            when(projectService.getVisibleProject(1L, "alice@taskhub.local")).thenReturn(project(1L, "TaskHub"));

            mockMvc.perform(get("/api/v1/projects/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("TaskHub"));
        }

        @Test
        void getProjectById_NotMember_Returns403() throws Exception {
            when(projectService.getVisibleProject(1L, "alice@taskhub.local"))
                    .thenThrow(new AccessDeniedException("Kein Zugriff auf dieses Projekt."));

            mockMvc.perform(get("/api/v1/projects/1"))
                    .andExpect(status().isForbidden());
        }

        @Test
        void getProjectById_Missing_Returns404() throws Exception {
            when(projectService.getVisibleProject(99L, "alice@taskhub.local"))
                    .thenThrow(new ResourceNotFoundException("Projekt nicht gefunden mit der ID: 99"));

            mockMvc.perform(get("/api/v1/projects/99"))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @WithMockUser(roles = "EMPLOYEE")
    class A17_Statistik {

        @Test
        void getStatistics_Returns200WithCounts() throws Exception {
            when(projectService.getProjectStatistics(1L)).thenReturn(new ProjectStatisticsDto(4, 1, 25));

            mockMvc.perform(get("/api/v1/projects/1/statistics"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalTasks").value(4))
                    .andExpect(jsonPath("$.doneTasks").value(1))
                    .andExpect(jsonPath("$.percentDone").value(25));
        }

        @Test
        void getStatistics_ProjectMissing_Returns404() throws Exception {
            when(projectService.getProjectStatistics(99L))
                    .thenThrow(new ResourceNotFoundException("Projekt nicht gefunden mit der ID: 99"));

            mockMvc.perform(get("/api/v1/projects/99/statistics"))
                    .andExpect(status().isNotFound());
        }
    }
}
