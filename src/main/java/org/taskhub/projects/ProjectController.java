package org.taskhub.projects;

import jakarta.validation.Valid;
import org.apache.coyote.Response;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.taskhub.projects.dto.ProjectCreateDto;
import org.taskhub.projects.dto.ProjectDetailDto;
import org.taskhub.projects.dto.ProjectProgressUpdateDto;
import org.taskhub.projects.dto.ProjectSummaryDto;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectDetailDto> getProjectById(@PathVariable Long id)
    {
        Project project = projectService.getProjectById(id);
        return ResponseEntity.ok(ProjectDetailDto.fromEntity(project));
    }

    @GetMapping()
    public ResponseEntity<List<ProjectSummaryDto>> getAllProjects()
    {
        List<Project> projects = projectService.getAllProjects();
        List<ProjectSummaryDto> response = projects.stream().map(ProjectSummaryDto::fromEntity).toList();

        return ResponseEntity.ok(response);
    }

    @PostMapping()
    public ResponseEntity<ProjectDetailDto> createProject(@Valid @RequestBody ProjectCreateDto dto)
    {
        Project createdProject  = projectService.createProject(dto);
         URI location = URI.create("/api/v1/projects/" + createdProject.getId());
        ProjectDetailDto response = ProjectDetailDto.fromEntity(createdProject);

        return ResponseEntity.created(location).body(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable Long id)
    {
        projectService.deleteProject(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/progress")
    public ResponseEntity<ProjectDetailDto> updateProjectProgress(@PathVariable Long id, @Valid @RequestBody ProjectProgressUpdateDto dto)
    {
        Project updatedProject = projectService.updateProjectProgress(id, dto.progress());

        ProjectDetailDto response = ProjectDetailDto.fromEntity(updatedProject);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{projectId}/lead/{userId}")
    public ResponseEntity<ProjectDetailDto> assignLeadToProject(@PathVariable Long projectId, @PathVariable Long userId)
    {
        Project assignedProject = projectService.assignLeadToProject(projectId, userId);

        ProjectDetailDto response = ProjectDetailDto.fromEntity(assignedProject);

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}/lead")
    public ResponseEntity<ProjectDetailDto> removeLeadFromProject(@PathVariable Long id)
    {
        Project project = projectService.removeLeadFromProject(id);

        ProjectDetailDto response = ProjectDetailDto.fromEntity(project);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{projectId}/users/{userId}")
    public ResponseEntity<ProjectDetailDto> addUserToProject(@PathVariable Long projectId, @PathVariable Long userId)
    {
        Project project = projectService.addUserToProject(projectId, userId);

        ProjectDetailDto response = ProjectDetailDto.fromEntity(project);

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{projectId}/users/{userId}")
    public ResponseEntity<ProjectDetailDto> removeUserFromProject(@PathVariable Long projectId, @PathVariable Long userId)
    {
        Project project = projectService.removeUserFromProject(projectId, userId);

        ProjectDetailDto response = ProjectDetailDto.fromEntity(project);

        return ResponseEntity.ok(response);
    }
}
